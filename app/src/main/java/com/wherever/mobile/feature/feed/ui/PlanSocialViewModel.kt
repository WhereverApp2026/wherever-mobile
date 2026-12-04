package com.wherever.mobile.feature.feed.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.feature.feed.domain.MomentSocialRepository
import com.wherever.mobile.feature.feed.domain.ReactionTab
import com.wherever.mobile.feature.feed.domain.SocialTarget
import com.wherever.mobile.feature.friends.domain.FriendsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Me gusta, comentarios y 13_Reacciones de un plan en 29_PlanAmigo y 39_Plan (specs/nv-74). */
@HiltViewModel
class PlanSocialViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    social: MomentSocialRepository,
    friends: FriendsRepository
) : SocialViewModel(SocialTarget.PLAN, checkNotNull(savedStateHandle["id"]), social, friends, ReactionTab.ALL)
