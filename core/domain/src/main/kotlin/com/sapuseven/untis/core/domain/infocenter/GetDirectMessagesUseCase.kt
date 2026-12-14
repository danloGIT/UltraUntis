package com.sapuseven.untis.core.domain.infocenter

import com.sapuseven.untis.core.domain.repository.DirectMessageRepository
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetDirectMessagesUseCase @Inject constructor(
	private val directMessageRepository: DirectMessageRepository,
) {
	operator fun invoke(user: User, forceRefresh: Boolean = false): Flow<Result<List<DirectMessage>>> {
		if (user.isAnonymous) return flowOf(Result.success(emptyList()))
		return directMessageRepository.getMessages(user, forceRefresh = forceRefresh)
			.map(Result.Companion::success)
			.catch { emit(Result.failure(it)) }
	}

	fun sent(user: User, forceRefresh: Boolean = false): Flow<Result<List<DirectMessage>>> {
		if (user.isAnonymous) return flowOf(Result.success(emptyList()))
		return directMessageRepository.getMessagesSent(user, forceRefresh = forceRefresh)
			.map(Result.Companion::success)
			.catch { emit(Result.failure(it)) }
	}

	operator fun invoke(user: User, messageId: Long, forceRefresh: Boolean = false): Flow<Result<DirectMessage>> =
		directMessageRepository.getMessage(user, messageId, forceRefresh = forceRefresh)
			.map(Result.Companion::success)
			.catch { emit(Result.failure(it)) }
}
