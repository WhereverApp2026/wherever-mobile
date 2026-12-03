package com.wherever.mobile.feature.groups.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.friends.domain.Friendship
import com.wherever.mobile.feature.friends.domain.FriendshipList
import com.wherever.mobile.feature.friends.domain.FriendshipPage
import com.wherever.mobile.feature.friends.domain.Person
import com.wherever.mobile.feature.groups.domain.GroupMember
import com.wherever.mobile.feature.groups.domain.MemberStatus
import com.wherever.mobile.testing.FakeFriendsRepository
import com.wherever.mobile.testing.FakeGroupsRepository
import com.wherever.mobile.testing.FakePlansRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleGroup
import com.wherever.mobile.testing.samplePlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** 43_CrearGrupo desde «Nuevo grupo» y desde un plan que ya tiene grupo (specs/nv-25, D-25g). */
@OptIn(ExperimentalCoroutinesApi::class)
class CreateGroupViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private lateinit var groups: FakeGroupsRepository
    private lateinit var plans: FakePlansRepository
    private lateinit var friends: FakeFriendsRepository

    @Before
    fun setUp() {
        groups = FakeGroupsRepository()
        plans = FakePlansRepository()
        friends = FakeFriendsRepository()
        friends.lists[FriendshipList.FRIENDS] = Result.Success(
            FriendshipPage(listOf(friend("u2", "Luis"), friend("u4", "Ana")), 0)
        )
    }

    private fun friend(id: String, name: String) = Friendship("f$id", Person(id, name, null, null), false, true)

    private fun viewModel(planId: String, groupId: String = "", fromPlan: Boolean = false) = CreateGroupViewModel(
        SavedStateHandle(mapOf("planId" to planId, "groupId" to groupId, "fromPlan" to fromPlan)),
        groups,
        groups,
        friends,
        plans
    )

    @Test
    fun `nuevo grupo pide el plan, sigue con los amigos y atras vuelve a los planes`() = runTest {
        val vm = viewModel(planId = "")
        advanceUntilIdle()

        assertTrue(vm.state.value.pickingPlan)
        assertEquals(listOf("plan1"), vm.state.value.plans.map { it.id })
        assertFalse(vm.state.value.canSubmit)

        vm.pickPlan("plan1")
        advanceUntilIdle()
        val form = vm.state.value
        assertFalse(form.pickingPlan)
        assertTrue(form.canChangePlan)
        assertEquals("Tarde de café", form.planName)
        assertEquals(listOf("Ana", "Luis"), form.friends.map { it.name })

        vm.toggle(form.friends.first())
        vm.toggle(form.friends.last())
        assertEquals(2, vm.state.value.selected.size)
        vm.submit()
        assertEquals(CreateGroupEvent.Done("new"), vm.events.first())
        assertEquals(listOf("create:plan1:u2,u4"), groups.calls)

        vm.changePlan()
        advanceUntilIdle()
        assertTrue(vm.state.value.pickingPlan)
        assertTrue(vm.state.value.selected.isEmpty())
    }

    @Test
    fun `si el plan ya tiene grupo y lo organizo invita a ese grupo en vez de crear otro`() = runTest {
        groups.planGroupResult = Result.Success(
            sampleGroup("g7").copy(
                iAmOrganizer = true,
                members = listOf(
                    GroupMember("yo", "Diego", null, true, MemberStatus.CONFIRMED),
                    GroupMember("u2", "Luis", null, false, MemberStatus.CONFIRMED)
                )
            )
        )
        val vm = viewModel(planId = "plan1")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.inviting)
        assertFalse(state.canPick("u2"))
        assertTrue(state.canPick("u4"))
        vm.toggle(state.friends.first { it.id == "u4" })
        vm.onName("No se usa al invitar")
        vm.submit()
        advanceUntilIdle()
        assertEquals(listOf("invite:g7:u4"), groups.calls)
    }

    @Test
    fun `si el grupo del plan lo organiza otra persona solo lleva al grupo`() = runTest {
        groups.planGroupResult = Result.Success(sampleGroup("g8"))
        val vm = viewModel(planId = "plan1")
        advanceUntilIdle()

        assertEquals("g8", vm.state.value.groupOfOther)
        assertFalse(vm.state.value.showsPicker)
        vm.submit()
        advanceUntilIdle()
        assertTrue(groups.calls.isEmpty())
    }

    @Test
    fun `un plan ajeno sin grupo no deja crear el grupo`() = runTest {
        plans.plan = samplePlan().copy(isOwner = false)
        val vm = viewModel(planId = "plan1")
        advanceUntilIdle()

        assertTrue(vm.state.value.notPlanOwner)
        assertNull(vm.state.value.groupOfOther)
        assertFalse(vm.state.value.canSubmit)
    }

    @Test
    fun `invitar amigos desde el plan invita sin nombre de grupo`() = runTest {
        val vm = viewModel(planId = "plan1", fromPlan = true)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.planInvite)
        assertFalse(state.inviting)
        vm.toggle(state.friends.first())
        vm.onName("No aplica")
        vm.submit()
        assertEquals(CreateGroupEvent.Done("new"), vm.events.first())
        assertEquals(listOf("create:plan1:u4"), groups.calls)
    }

    @Test
    fun `invitar amigos desde el plan sin amigos manda a agregar amigos`() = runTest {
        friends.lists[FriendshipList.FRIENDS] = Result.Success(FriendshipPage(emptyList(), 0))
        val vm = viewModel(planId = "plan1", fromPlan = true)
        advanceUntilIdle()

        assertEquals(CreateGroupEvent.NoFriends, vm.events.first())
    }

    @Test
    fun `nuevo grupo sin amigos se queda y ofrece agregar amigos`() = runTest {
        friends.lists[FriendshipList.FRIENDS] = Result.Success(FriendshipPage(emptyList(), 0))
        val vm = viewModel(planId = "plan1")
        advanceUntilIdle()

        assertTrue(vm.state.value.friends.isEmpty())
        assertFalse(vm.state.value.planInvite)
    }
}
