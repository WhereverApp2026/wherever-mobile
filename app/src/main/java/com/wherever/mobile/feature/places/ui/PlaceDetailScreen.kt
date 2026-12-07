package com.wherever.mobile.feature.places.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ButtonText
import com.wherever.mobile.core.designsystem.CircleIconButton
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.Gold
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.Mint
import com.wherever.mobile.core.designsystem.MintTint
import com.wherever.mobile.core.designsystem.Radius
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.SelectChip
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.Strokes
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverDialog
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverSnackbarHost
import com.wherever.mobile.core.designsystem.WhereverTextButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.places.domain.AspectRatings
import com.wherever.mobile.feature.places.domain.DaySchedule
import com.wherever.mobile.feature.places.domain.PlaceDetail
import com.wherever.mobile.feature.places.domain.ReportReason
import com.wherever.mobile.feature.places.domain.Review

internal const val MAX_RATING = 5f
private const val STAR = "★"
private val STAR_FILTERS = (MAX_RATING.toInt() downTo 1).toList()

/** 20_FichaNegocio. */
@Composable
fun PlaceDetailRoute(
    onBack: () -> Unit,
    onReserve: (id: String, name: String) -> Unit,
    onReviews: (id: String, name: String) -> Unit = { _, _ -> },
    onSeal: () -> Unit = {},
    onMenu: (id: String, name: String) -> Unit = { _, _ -> },
    onArrive: (id: String, name: String) -> Unit = { _, _ -> },
    onPostcards: (id: String, name: String) -> Unit = { _, _ -> },
    viewModel: PlaceDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val message = state.message?.asString()
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            viewModel.messageShown()
        }
    }
    Scaffold(snackbarHost = { WhereverSnackbarHost(snackbar) }) { padding ->
        val place = state.place
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding)) {
            when {
                place != null -> PlaceContent(
                    place,
                    state,
                    viewModel,
                    onBack,
                    PlaceLinks(onReserve, onReviews, onSeal, onMenu, onArrive, onPostcards)
                )
                state.loading -> LoadingState()
                else -> ErrorState(state.error?.asString().orEmpty(), onRetry = viewModel::load)
            }
            if (place == null) {
                BackCircleButton(onBack, Modifier.safeDrawingPadding().padding(Spacing.M))
            }
        }
    }
    state.report?.let { form ->
        ReportDialog(
            form = form,
            onReason = viewModel::onReportReason,
            onDetail = viewModel::onReportDetail,
            onSend = viewModel::sendReport,
            onDismiss = viewModel::closeReport
        )
    }
}

/** Con una reserva hoy aquí: check-in con el código del mostrador o la ubicación (nv-71, D-71c). */
private fun LazyListScope.arriveItem(place: PlaceDetail, show: Boolean, onArrive: (String, String) -> Unit) {
    if (!show) return
    item {
        WhereverPrimaryButton(
            text = stringResource(R.string.arrival_register),
            onClick = { onArrive(place.id, place.name) },
            modifier = Modifier.padding(horizontal = ScreenPadding),
            tag = "place_arrive"
        )
    }
}

/** Salidas de la ficha a otras pantallas. */
private data class PlaceLinks(
    val onReserve: (id: String, name: String) -> Unit,
    val onReviews: (id: String, name: String) -> Unit,
    val onSeal: () -> Unit,
    val onMenu: (id: String, name: String) -> Unit,
    val onArrive: (id: String, name: String) -> Unit,
    val onPostcards: (id: String, name: String) -> Unit
)

@Composable
private fun PlaceContent(
    place: PlaceDetail,
    state: PlaceDetailUiState,
    viewModel: PlaceDetailViewModel,
    onBack: () -> Unit,
    links: PlaceLinks
) {
    val onReserve = links.onReserve
    val onReviews = links.onReviews
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(bottom = Spacing.XXXL),
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier.fillMaxSize().safeDrawingPadding().testTag("place_detail")
    ) {
        item {
            Box {
                Photos(place.photos, place.location.orNullIfMissing())
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BackCircleButton(onBack)
                    CircleIconButton(
                        icon = if (state.favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        description = stringResource(
                            if (state.favorite) R.string.place_favorite_remove else R.string.place_favorite_add
                        ),
                        onClick = viewModel::toggleFavorite,
                        modifier = Modifier.testTag("place_favorite")
                    )
                }
            }
        }
        item { Header(place, links.onSeal) }
        friendsItem(state)
        item { Actions(place, context) }
        arriveItem(place, state.canArrive, links.onArrive)
        if (place.acceptsReservations) {
            item {
                WhereverPrimaryButton(
                    text = stringResource(R.string.place_reserve),
                    onClick = { onReserve(place.id, place.name) },
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                    tag = "place_reserve"
                )
            }
        }
        if (place.description.isNotBlank()) item { Section(R.string.place_about) { Text(place.description) } }
        item { Section(R.string.place_schedule) { Schedule(place.schedules, state.today) } }
        if (place.reviews > 0) item { Section(R.string.place_aspects) { Aspects(place.aspects) } }
        state.traffic?.let { traffic -> item { Section(R.string.place_traffic) { TrafficBars(traffic) } } }
        if (state.menu.isNotEmpty()) {
            item {
                Section(R.string.place_menu) {
                    Menu(state.menu)
                    // specs/nv-85: entrada a 112 (secciones, fotos y detalle).
                    WhereverTextLink(
                        stringResource(R.string.place_see_menu),
                        { links.onMenu(place.id, place.name) },
                        modifier = Modifier.testTag("place_see_menu")
                    )
                }
            }
        }
        if (place.services.isNotEmpty() || place.accessibility.isNotEmpty() || place.dietOptions.isNotEmpty()) {
            item { Section(R.string.place_services) { Features(place) } }
        }
        postcardsItem(place, state.postcards, links.onPostcards)
        item { ReviewsHeader(state, viewModel) }
        // specs/nv-32: entrada a 80_ResLugar (filtros, Útil y Reportar).
        if (place.reviews > 0) {
            item {
                WhereverTextLink(
                    stringResource(R.string.place_see_reviews),
                    { onReviews(place.id, place.name) },
                    modifier = Modifier.padding(horizontal = ScreenPadding).testTag("place_see_reviews")
                )
            }
        }
        if (state.reviews.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.place_reviews_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                )
            }
        }
        items(state.reviews, key = { it.id }) { review ->
            ReviewCard(review, review.id in state.usefulMarked) { viewModel.markUseful(review.id) }
        }
        if (state.reviewsCursor != null) {
            item {
                WhereverOutlinedButton(
                    text = stringResource(R.string.place_reviews_more),
                    onClick = viewModel::loadMoreReviews,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                )
            }
        }
        item {
            WhereverTextLink(
                stringResource(R.string.place_report),
                viewModel::openReport,
                modifier = Modifier.padding(horizontal = ScreenPadding)
            )
        }
    }
}

/** Sin ubicación la API manda 0,0: ese punto no es el lugar y la portada queda con el ícono. */
private fun GeoPoint.orNullIfMissing(): GeoPoint? = takeIf { lat != 0.0 || lng != 0.0 }

@Composable
private fun Photos(photos: List<String>, location: GeoPoint?) {
    if (photos.size <= 1) {
        PlacePhoto(photos.firstOrNull(), height = Sizes.HeroImage, location = location)
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            items(photos) { url ->
                PlacePhoto(url, height = Sizes.HeroImage, modifier = Modifier.width(Sizes.GalleryPhotoWidth))
            }
        }
    }
}

@Composable
private fun Header(place: PlaceDetail, onSeal: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.S)
    ) {
        Text(place.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        PlaceMetaLine(place.category, place.priceLevel, null, place.openNow)
        RatingRow(place.rating, place.reviews)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (place.verified) StatusPill(stringResource(R.string.place_verified), container = MintTint)
            // 34_Sello: qué es y quién más lo tiene.
            if (place.excellenceSeal) {
                val openSeal = stringResource(R.string.seal_open)
                StatusPill(
                    stringResource(R.string.place_seal),
                    modifier = Modifier.clickable(onClickLabel = openSeal, onClick = onSeal).testTag("place_seal")
                )
            }
        }
        if (place.averagePrice > 0) {
            Text(
                stringResource(R.string.place_average_price, place.averagePrice),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (place.address.isNotBlank()) {
            Text(
                place.address,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** US-070 ruta y llamada; US-072 compartir. */
@Composable
private fun Actions(place: PlaceDetail, context: Context) {
    val shareText = stringResource(R.string.place_share_text, place.name, place.address)
    val shareTitle = stringResource(R.string.place_share)
    val route = @Composable { modifier: Modifier ->
        WhereverOutlinedButton(
            text = stringResource(R.string.place_route),
            icon = Icons.Outlined.Place,
            onClick = {
                val point = "${place.location.lat},${place.location.lng}"
                val uri = "geo:$point?q=$point"
                context.startSafely(Intent(Intent.ACTION_VIEW, uri.toUri()))
            },
            modifier = modifier,
            tag = "place_route"
        )
    }
    val call = @Composable { phone: String, modifier: Modifier ->
        WhereverOutlinedButton(
            text = stringResource(R.string.place_call),
            icon = Icons.Outlined.Call,
            onClick = { context.startSafely(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri())) },
            modifier = modifier,
            tag = "place_call"
        )
    }
    val share = @Composable {
        CircleIconButton(Icons.Outlined.Share, shareTitle, onClick = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
            context.startSafely(Intent.createChooser(send, shareTitle))
        })
    }
    // Con letra o pantalla grande, «Cómo llegar» y «Llamar» lado a lado se cortaban («Cómo lle…»). Se mide el texto
    // con el estilo del botón: si no cabe, «Llamar» baja a su renglón (specs/nv-57).
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labels = listOf(stringResource(R.string.place_route), stringResource(R.string.place_call))
    BoxWithConstraints(modifier = Modifier.padding(horizontal = ScreenPadding)) {
        val textWidth = with(density) { labels.maxOf { measurer.measure(it, ButtonText).size.width }.toDp() }
        val needed = Sizes.IconM + Spacing.S + textWidth + Spacing.L * 2 + Strokes.Hairline * 2
        val available = (maxWidth - Sizes.TouchTarget - Spacing.S * 2) / 2
        val stacked = place.phone != null && needed > available
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                route(Modifier.weight(1f))
                if (!stacked) place.phone?.let { call(it, Modifier.weight(1f)) }
                share()
            }
            if (stacked) place.phone?.let { call(it, Modifier.fillMaxWidth()) }
        }
    }
}

private fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Sin app de mapas o de teléfono: no hay nada que abrir.
    }
}

@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.S)
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        content()
    }
}

private val DAY_NAMES = listOf(
    R.string.day_sunday,
    R.string.day_monday,
    R.string.day_tuesday,
    R.string.day_wednesday,
    R.string.day_thursday,
    R.string.day_friday,
    R.string.day_saturday
)

@Composable
private fun Schedule(schedules: List<DaySchedule>, today: Int) {
    if (schedules.isEmpty()) {
        Text(stringResource(R.string.place_schedule_unknown), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        schedules.sortedBy { (it.day - today + DAY_NAMES.size) % DAY_NAMES.size }.forEach { day ->
            val weight = if (day.day == today) FontWeight.Bold else FontWeight.Normal
            Row {
                Text(
                    stringResource(DAY_NAMES[day.day.coerceIn(0, DAY_NAMES.lastIndex)]),
                    fontWeight = weight,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (day.closed) stringResource(R.string.place_closed_day) else "${day.opens} – ${day.closes}",
                    fontWeight = weight
                )
            }
        }
    }
}

@Composable
private fun ReviewsHeader(state: PlaceDetailUiState, viewModel: PlaceDetailViewModel) {
    Column(
        modifier = Modifier.padding(horizontal = ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.S)
    ) {
        Text(
            stringResource(R.string.place_reviews),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            item {
                SelectChip(
                    stringResource(R.string.place_reviews_recent),
                    state.reviewQuery.recent,
                    { viewModel.onRecentOrder(!state.reviewQuery.recent) },
                    tag = "reviews_recent"
                )
            }
            items(STAR_FILTERS) { stars ->
                SelectChip(
                    stringResource(R.string.place_reviews_stars, stars),
                    state.reviewQuery.stars == stars,
                    { viewModel.onStarsFilter(stars) },
                    tag = "reviews_stars_$stars"
                )
            }
        }
    }
}

/** US-111: toda reseña pública viene de una visita verificada (backend nv-62). */
@Composable
private fun ReviewCard(review: Review, markedUseful: Boolean, onUseful: () -> Unit) {
    SurfaceCard(modifier = Modifier.padding(horizontal = ScreenPadding).testTag("review_${review.id}")) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    review.author.ifBlank { stringResource(R.string.place_review_anonymous) },
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(stringResource(R.string.place_review_visited), container = MintTint)
            }
            val starsDescription = stringResource(R.string.place_review_stars_a11y, review.rating)
            Text(
                STAR.repeat(review.rating.coerceIn(0, MAX_RATING.toInt())),
                color = Gold,
                modifier = Modifier.semantics { contentDescription = starsDescription }
            )
            if (review.comment.isNotBlank()) Text(review.comment, style = MaterialTheme.typography.bodyMedium)
            if (review.chips.isNotEmpty()) {
                Text(review.chips.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = Mint)
            }
            review.businessReply?.let { reply ->
                BusinessReply(reply)
            }
            WhereverTextButton(onClick = onUseful, enabled = !markedUseful) {
                Icon(Icons.Outlined.ThumbUp, contentDescription = null)
                Spacer(Modifier.width(Spacing.S))
                Text(stringResource(R.string.place_review_useful, review.useful + if (markedUseful) 1 else 0))
            }
        }
    }
}

@Composable
private fun BusinessReply(reply: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.M))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(Spacing.M)
    ) {
        Text(stringResource(R.string.place_review_reply), style = MaterialTheme.typography.labelMedium)
        Text(reply, style = MaterialTheme.typography.bodySmall)
    }
}

private val REPORT_REASONS = listOf(
    ReportReason.SCHEDULE to R.string.report_schedule,
    ReportReason.PRICE to R.string.report_price,
    ReportReason.CLOSED to R.string.report_closed,
    ReportReason.LOCATION to R.string.report_location,
    ReportReason.OTHER to R.string.report_other
)

/** US-073: reportar información incorrecta. */
@Composable
private fun ReportDialog(
    form: ReportForm,
    onReason: (ReportReason) -> Unit,
    onDetail: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit
) {
    WhereverDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.place_report)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                REPORT_REASONS.forEach { (reason, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = form.reason == reason, role = Role.RadioButton) { onReason(reason) }
                            .testTag("report_${reason.apiValue}")
                    ) {
                        RadioButton(selected = form.reason == reason, onClick = null)
                        Spacer(Modifier.width(Spacing.S))
                        Text(stringResource(label))
                    }
                }
                LabeledTextField(
                    label = stringResource(R.string.report_detail),
                    value = form.detail,
                    onValueChange = onDetail,
                    singleLine = false,
                    supporting = stringResource(R.string.common_char_count, form.detail.length, REPORT_DETAIL_MAX),
                    tag = "report_detail"
                )
                form.error?.let { ErrorBanner(it.asString()) }
            }
        },
        confirmButton = {
            WhereverTextButton(onClick = onSend, enabled = form.canSend, modifier = Modifier.testTag("report_send")) {
                Text(stringResource(R.string.report_send))
            }
        },
        dismissButton = { WhereverTextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}

private const val PREVIEW_LAT = 20.0589
private const val PREVIEW_LNG = -99.3352

/** Botones de la ficha con teléfono: en «chica con letra grande», Llamar baja de renglón (specs/nv-57). */
@Preview
@Composable
internal fun PlaceActionsPreview() {
    val place = PlaceDetail(
        id = "p1",
        name = "Restaurante Cafe Madero",
        category = "restaurante",
        description = "",
        tags = emptyList(),
        priceLevel = 2,
        averagePrice = 180,
        location = GeoPoint(PREVIEW_LAT, PREVIEW_LNG),
        address = "Tula Iturbe 108, Villas del Salitre, Tula de Allende, Hidalgo",
        phone = "7731234567",
        schedules = emptyList(),
        photos = emptyList(),
        services = emptyList(),
        accessibility = emptyList(),
        dietOptions = emptyList(),
        acceptsReservations = true,
        rating = 0.0,
        reviews = 0,
        aspects = AspectRatings(0.0, 0.0, 0.0, 0.0, 0.0),
        verified = false,
        excellenceSeal = false,
        openNow = true
    )
    WhereverTheme {
        Column(Modifier.background(MaterialTheme.colorScheme.background).padding(vertical = Spacing.L)) {
            Actions(place, LocalContext.current)
        }
    }
}
