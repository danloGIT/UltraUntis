package com.sapuseven.untis.feature.timetable.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sapuseven.untis.core.domain.repository.UserProfileRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.model.user.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserListViewModel @Inject constructor(
	private val userRepository: UserRepository,
	private val userProfileRepository: UserProfileRepository,
) : ViewModel() {
	private val userProfileImageUrls = MutableStateFlow<Map<Long, String>>(emptyMap())

	init {
		userRepository.observeAllUsers()
			.distinctUntilChangedBy { users -> users.map { it.id } }
			.onEach { users ->
				val missing = users.filter { it.id !in userProfileImageUrls.value }
				if (missing.isEmpty()) return@onEach
				val resolved = coroutineScope {
					missing.map { user ->
						async {
							user.id to runCatching { userProfileRepository.getProfileImageUrl(user) }.getOrNull()
						}
					}.awaitAll()
				}.mapNotNull { (id, url) -> if (!url.isNullOrBlank()) id to url else null }.toMap()
				if (resolved.isNotEmpty()) {
					userProfileImageUrls.update { it + resolved }
				}
			}
			.launchIn(viewModelScope)
	}

	val uiState: StateFlow<UserListUiState> = combine(
		userRepository.observeAllUsers(),
		userProfileImageUrls,
	) { users, urls ->
		UserListUiState(
			users = users,
			userProfileImageUrls = urls,
		)
	}.stateIn(
		scope = viewModelScope,
		initialValue = UserListUiState(),
		started = SharingStarted.WhileSubscribed(5_000),
	)

	fun deleteUser(userId: Long) = viewModelScope.launch {
		userRepository.deleteUser(userId)
	}
}

data class UserListUiState(
	val users: List<User> = emptyList(),
	val userProfileImageUrls: Map<Long, String> = emptyMap(),
)
