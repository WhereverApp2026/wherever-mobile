package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.security.SessionTokens
import com.wherever.mobile.feature.friends.data.FriendsApi
import com.wherever.mobile.feature.friends.data.FriendsRepositoryImpl
import com.wherever.mobile.feature.friends.data.PersonProfileApi
import com.wherever.mobile.feature.friends.data.PersonProfileRepositoryImpl
import com.wherever.mobile.testing.ApiDoc
import com.wherever.mobile.testing.FakeTokenStore
import com.wherever.mobile.testing.RealNetwork
import com.wherever.mobile.testing.reply
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/** nv-77 (Data): perfil de otra persona y sus pestañas con la cadena de red real (backend nv-78, nv-81, nv-82). */
class PersonProfileIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private lateinit var friends: FriendsRepositoryImpl
    private lateinit var profile: PersonProfileRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val network = RealNetwork(server, FakeTokenStore(SessionTokens("vigente", "r", "2026-12-05T15:00:00Z")))
        friends = FriendsRepositoryImpl(network.retrofit.create(FriendsApi::class.java))
        profile = PersonProfileRepositoryImpl(network.retrofit.create(PersonProfileApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    // Respuestas reales de staging (2026-12-05, QA A mira a QA B), sin ids reales.
    private val person = """{"id":"u2","nombre":"QA B","nombre_usuario":"qa_b","foto_url":"","descripcion":"",
        "relacion":"amigo","nivel":{"numero":3,"nombre":"Explorador"},"contadores":{"planes":3,"amigos":3,"resenas":2},
        "insignias_destacadas":[{"id":"resenista","nombre":"Reseñista","ganada_en":"2026-11-22T19:40:06.006Z"}],
        "insignias_total":3,"amigos_en_comun":0,"grupos_en_comun":11,"silenciado":false,"degradado":false}"""

    @Test
    fun `perfil con contadores, descripcion vacia e insignias destacadas`() = runTest {
        server.reply(200, person)

        val detail = (friends.person("u2") as Result.Success).data

        assertNull(detail.description)
        assertEquals(3, detail.counters.plans)
        assertEquals(2, detail.counters.reviews)
        assertEquals(listOf("Reseñista"), detail.highlightedBadges.map { it.name })
        assertEquals(3, detail.badgesTotal)
    }

    @Test
    fun `actividad cerrada manda contadores nulos y se leen como privados`() = runTest {
        server.reply(
            200,
            """{"id":"u3","nombre":"Luis","relacion":"ninguna",
                "contadores":{"planes":null,"amigos":null,"resenas":null},
                "insignias_destacadas":[],"insignias_total":0}"""
        )

        val detail = (friends.person("u3") as Result.Success).data

        assertTrue(detail.counters.hidden)
        assertTrue(detail.highlightedBadges.isEmpty())
    }

    @Test
    fun `momentos, planes y resenas paginan con cursor y el ultimo cursor vacio es nulo`() = runTest {
        server.reply(
            200,
            """{"items":[{"id":"m1","autor":{"id":"u2","nombre_usuario":"qa_b"},"postal":{"id":"pc1",
                "imagen_url":"https://img/m1.jpg","estilo":"clasica","texto":""},"negocio_id":null,
                "texto":"Tacos al pastor QA","visibilidad":"amigos","estado":"publicado","plan_id":"p1",
                "reacciones_total":1,"comentarios_total":0,"propio":false,"version":1,
                "creado_en":"2026-12-01T19:35:24.619Z"}],"siguiente_cursor":"c2"}"""
        )
        server.reply(
            200,
            """{"items":[{"id":"p1","nombre":"Domingo de jardín QA","personas":3,"movilidad":"auto",
                "costo_por_persona":320,"veces_clonado":1,"paradas":[{"lugar":{"id":"n1","nombre":"Restaurante Cafe Madero",
                "foto_portada":"https://img/n1.jpg"},"llega":"2026-12-07T22:00:00Z","minutos":60},
                {"llega":"2026-12-07T23:30:00Z","minutos":45}]}],"siguiente_cursor":""}"""
        )
        server.reply(
            200,
            """{"items":[{"id":"r1","negocio":{"id":"n1","nombre":"Restaurante Cafe Madero","slug":"cafe-madero"},
                "calificacion":5,"aspectos":{"sabor":5},"chips":[],"comentario":"Muy buena comida.","fotos":[],"util":0,
                "respuesta_negocio":{"texto":"¡Gracias!","fecha":"2026-11-26T10:00:00Z"},
                "creado_en":"2026-11-25T18:19:03.236Z"}],"siguiente_cursor":""}"""
        )

        val moments = (profile.moments("u2") as Result.Success).data
        val momentsRequest = server.takeRequest()
        val plans = (profile.plans("u2", "c9") as Result.Success).data
        val plansRequest = server.takeRequest()
        val reviews = (profile.reviews("u2") as Result.Success).data

        assertEquals("/api/v1/personas/u2/momentos", momentsRequest.url.encodedPath)
        assertNull(momentsRequest.url.queryParameter("cursor"))
        assertEquals("https://img/m1.jpg", moments.items.single().imageUrl)
        assertEquals("c2", moments.nextCursor)
        assertEquals("/api/v1/personas/u2/planes", plansRequest.url.encodedPath)
        assertEquals("c9", plansRequest.url.queryParameter("cursor"))
        assertEquals(listOf("Restaurante Cafe Madero", null), plans.items.single().stops.map { it.placeName })
        assertNull(plans.nextCursor)
        assertEquals("/api/v1/personas/u2/resenas", server.takeRequest().url.encodedPath)
        val review = reviews.items.single()
        assertEquals("n1", review.placeId)
        assertEquals("¡Gracias!", review.reply)
        assertNull(reviews.nextCursor)
    }

    @Test
    fun `insignias ganadas y bloqueo o cuenta borrada es NotFound`() = runTest {
        server.reply(200, """{"insignias":[{"id":"racha_3","nombre":"Racha de 3 semanas","ganada_en":"2026-12-02"}]}""")
        server.reply(404, ApiDoc.error(404, "usuario no encontrado"))

        assertEquals(listOf("Racha de 3 semanas"), (profile.badges("u2") as Result.Success).data.map { it.name })
        assertEquals("/api/v1/personas/u2/insignias", server.takeRequest().url.encodedPath)
        assertTrue((profile.moments("u9") as Result.Failure).error is AppError.NotFound)
    }
}
