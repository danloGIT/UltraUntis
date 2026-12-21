package com.sapuseven.untis.feature.infocenter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sapuseven.untis.core.domain.infocenter.GetAbsencesUseCase
import com.sapuseven.untis.core.domain.infocenter.GetDirectMessagesUseCase
import com.sapuseven.untis.core.domain.infocenter.GetExamsUseCase
import com.sapuseven.untis.core.domain.infocenter.GetExcusesUseCase
import com.sapuseven.untis.core.domain.infocenter.GetHomeworkUseCase
import com.sapuseven.untis.core.domain.infocenter.GetMessagesOfDayUseCase
import com.sapuseven.untis.core.domain.infocenter.GetOfficeHoursUseCase
import com.sapuseven.untis.core.domain.repository.CustomHomeworkRepository
import com.sapuseven.untis.core.domain.repository.DirectMessageRepository
import com.sapuseven.untis.core.domain.repository.ElementRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.HomeworkNotificationService
import com.sapuseven.untis.core.model.messages.MessageRecipientOption
import com.sapuseven.untis.core.model.messages.MessagingPermissions
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.user.UserRight
import com.sapuseven.untis.feature.infocenter.pages.AbsencesUiState
import com.sapuseven.untis.feature.infocenter.pages.EventsUiState
import com.sapuseven.untis.feature.infocenter.pages.OfficeHoursUiState
import com.sapuseven.untis.feature.infocenter.pages.messages.Message
import com.sapuseven.untis.feature.infocenter.pages.messages.MessageDetailsState
import com.sapuseven.untis.feature.infocenter.pages.messages.MessagesUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import java.io.File
import javax.inject.Inject

enum class MessageFolder {
	INBOX,
	SENT,
}

@HiltViewModel
class InfoCenterViewModel @Inject constructor(
	userRepository: UserRepository,
	elementRepository: ElementRepository,
	private val customHomeworkRepository: CustomHomeworkRepository,
	private val directMessageRepository: DirectMessageRepository,
	private val homeworkNotificationService: HomeworkNotificationService,
	private val getDirectMessages: GetDirectMessagesUseCase,
	getMessagesOfDay: GetMessagesOfDayUseCase,
	getExams: GetExamsUseCase,
	getHomework: GetHomeworkUseCase,
	getAbsences: GetAbsencesUseCase,
	getExcuses: GetExcusesUseCase,
	getOfficeHours: GetOfficeHoursUseCase,
	private val clock: Clock = Clock.System,
	private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {
	private val activeUser = userRepository.observeActiveUser()
		.stateIn(viewModelScope, SharingStarted.Eagerly, null)

	private suspend fun requireActiveUser() = activeUser.value ?: currentUser.filterNotNull().first()

	private val currentUser = userRepository.observeActiveUser()

	val subjects: StateFlow<List<Element>> = elementRepository.timetableElements
		.map { it[ElementType.SUBJECT].orEmpty() }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

	private fun hasRight(right: UserRight): StateFlow<Boolean> = currentUser
		.map { it?.hasRight(right) ?: false }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

	val shouldShowAbsences = hasRight(UserRight.R_MY_ABSENCES)
	val shouldShowAbsencesAdd = hasRight(UserRight.W_OWN_ABSENCE)
	val shouldShowAbsencesAddReason = hasRight(UserRight.W_OWN_ABSENCEREASON)
	val shouldShowOfficeHours = hasRight(UserRight.R_OFFICEHOURS)

	private val _selectedMessage = MutableStateFlow<Message?>(null)
	private val _selectedFolder = MutableStateFlow(MessageFolder.INBOX)
	val selectedFolder: StateFlow<MessageFolder> = _selectedFolder.asStateFlow()

	private val _refreshTrigger = MutableStateFlow(0)
	private val _detailsRefreshTrigger = MutableStateFlow(0)

	private val _permissions = MutableStateFlow(MessagingPermissions(canSend = true))
	val messagingPermissions: StateFlow<MessagingPermissions> = _permissions.asStateFlow()

	private val _recipients = MutableStateFlow<List<MessageRecipientOption>>(emptyList())
	val recipients: StateFlow<List<MessageRecipientOption>> = _recipients.asStateFlow()

	private val _isLoadingRecipients = MutableStateFlow(false)
	val isLoadingRecipients: StateFlow<Boolean> = _isLoadingRecipients.asStateFlow()

	private val _isSendingMessage = MutableStateFlow(false)
	val isSendingMessage: StateFlow<Boolean> = _isSendingMessage.asStateFlow()

	private val _sendMessageError = MutableStateFlow<String?>(null)
	val sendMessageError: StateFlow<String?> = _sendMessageError.asStateFlow()

	private val _downloadingAttachmentKey = MutableStateFlow<String?>(null)
	val downloadingAttachmentKey: StateFlow<String?> = _downloadingAttachmentKey.asStateFlow()

	private val _attachmentError = MutableStateFlow<String?>(null)
	val attachmentError: StateFlow<String?> = _attachmentError.asStateFlow()

	private val _messageListState = combine(
		currentUser.filterNotNull(),
		_selectedFolder,
		_refreshTrigger,
	) { user, folder, refreshCount ->
		Triple(user, folder, refreshCount > 0)
	}.flatMapLatest { (user, folder, force) ->
		if (folder == MessageFolder.SENT) {
			getDirectMessages.sent(user, forceRefresh = force)
				.keepLastSuccessWithError()
				.map<Pair<Result<List<com.sapuseven.untis.core.model.messages.DirectMessage>>?, Throwable?>, Pair<Result<List<com.sapuseven.untis.core.model.messages.DirectMessage>>?, Throwable?>?> { it }
				.onStart { emit(null) }
				.map { sent ->
					if (sent == null) {
						MessagesUiState.Success(
							errors = emptyList(),
							messages = emptyList(),
							folder = MessageFolder.SENT,
							isLoading = true,
						)
					} else {
						MessagesUiState.Success(
							errors = listOfNotNull(sent.second),
							messages = sent.first?.getOrDefault(emptyList()).orEmpty().map(Message::Direct).distinctBy { it.id },
							folder = MessageFolder.SENT,
							isLoading = false,
						)
					}
				}
		} else {
			combine(
				getMessagesOfDay(user)
					.keepLastSuccessWithError()
					.map<Pair<Result<List<com.sapuseven.untis.core.model.messages.MessageOfDay>>?, Throwable?>, Pair<Result<List<com.sapuseven.untis.core.model.messages.MessageOfDay>>?, Throwable?>?> { it }
					.onStart { emit(null) },
				getDirectMessages(user, forceRefresh = force)
					.keepLastSuccessWithError()
					.map<Pair<Result<List<com.sapuseven.untis.core.model.messages.DirectMessage>>?, Throwable?>, Pair<Result<List<com.sapuseven.untis.core.model.messages.DirectMessage>>?, Throwable?>?> { it }
					.onStart { emit(null) },
			) { day, direct ->
				if (day == null && direct == null) {
					MessagesUiState.Loading
				} else {
					MessagesUiState.Success(
						errors = listOfNotNull(day?.second, direct?.second),
						messages = (day?.first?.getOrDefault(emptyList()).orEmpty().map(Message::Day) +
							direct?.first?.getOrDefault(emptyList()).orEmpty().map(Message::Direct))
							.distinctBy { it.id },
						folder = MessageFolder.INBOX,
					)
				}
			}
		}
	}.stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(5_000),
		initialValue = MessagesUiState.Loading
	)

	private val _messageDetailsState = combine(
		_selectedMessage,
		_detailsRefreshTrigger,
	) { message, refreshCount -> message to (refreshCount > 0) }
		.flatMapLatest { (message, force) ->
			if (message == null) return@flatMapLatest flowOf(null)

			if (message is Message.Day) {
				flowOf(MessageDetailsState.Success(message, message.content, null))
			} else {
				currentUser.filterNotNull().flatMapLatest { user ->
					getDirectMessages(user, message.id.removePrefix("direct-").toLong(), forceRefresh = force)
						.map { result ->
							result.fold(
								onSuccess = { direct ->
									MessageDetailsState.Success(
										message = Message.Direct(direct),
										fullContent = direct.body ?: message.content,
										fullDirectMessage = direct,
									)
								},
								onFailure = { error ->
									val fallbackDirect = (message as? Message.Direct)?.directMessage
									if (!message.content.isNullOrBlank()) {
										MessageDetailsState.Success(
											message = message,
											fullContent = message.content,
											fullDirectMessage = fallbackDirect,
										)
									} else {
										MessageDetailsState.Error(
											message,
											error.message ?: "Unknown error"
										)
									}
								}
							)
						}
						.onStart { emit(MessageDetailsState.Loading(message)) }
				}
			}
		}

	val messagesState =
		combine(_messageListState, _messageDetailsState) { listState, detailsState ->
			if (detailsState != null) {
				MessagesUiState.Details(detailsState)
			} else {
				listState
			}
		}.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = MessagesUiState.Loading
		)

	val eventsState = combine(
		currentUser.filterNotNull(),
		_refreshTrigger,
	) { user, _ -> user }
		.flatMapLatest { user ->
			combine(
				getExams(user)
					.keepLastSuccessResult()
					.map<Result<List<com.sapuseven.untis.core.model.timetable.Exam>>, Result<List<com.sapuseven.untis.core.model.timetable.Exam>>?> { it }
					.onStart { emit(null) },
				getHomework(user)
					.keepLastSuccessResult()
					.map<Result<List<com.sapuseven.untis.core.model.timetable.Homework>>, Result<List<com.sapuseven.untis.core.model.timetable.Homework>>?> { it }
					.onStart { emit(null) },
			) { exams, homework ->
				if (exams == null && homework == null) {
					EventsUiState.Loading
				} else {
					EventsUiState.Success(
						exams = exams ?: Result.success(emptyList()),
						homework = homework ?: Result.success(emptyList()),
						examsLoading = exams == null,
						homeworkLoading = homework == null,
					)
				}
			}
		}.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = EventsUiState.Loading
		)

	val homeworkStats: StateFlow<HomeworkStats> = eventsState
		.map { state ->
			val hw = (state as? EventsUiState.Success)?.homework?.getOrNull().orEmpty()
			computeHomeworkStats(hw, clock.todayIn(zone))
		}
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = HomeworkStats(),
		)

	val absencesState = combine(
		shouldShowAbsences,
		_refreshTrigger,
	) { hasRight, _ -> hasRight }
		.flatMapLatest { hasRight ->
			if (!hasRight) flowOf(AbsencesUiState.Hidden)
			else currentUser.filterNotNull().flatMapLatest { user ->
				combine(
					getAbsences(user).keepLastSuccessResult(),
					getExcuses(user),
					AbsencesUiState::Success,
				)
			}
		}.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = AbsencesUiState.Loading
		)

	val officeHoursState = combine(
		shouldShowOfficeHours,
		_refreshTrigger,
	) { hasRight, _ -> hasRight }
		.flatMapLatest { hasRight ->
			if (!hasRight) flowOf(OfficeHoursUiState.Hidden)
			else currentUser.filterNotNull().flatMapLatest { user ->
				getOfficeHours(user).keepLastSuccessResult().map { OfficeHoursUiState.Success(it) }
			}
		}.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = OfficeHoursUiState.Loading
		)

	private fun <T> Flow<Result<T>>.keepLastSuccessResult(): Flow<Result<T>> = flow {
		var lastSuccess: Result<T>? = null
		collect { result ->
			if (result.isSuccess) {
				lastSuccess = result
				emit(result)
			} else {
				emit(lastSuccess ?: result)
			}
		}
	}

	private fun <T> Flow<Result<T>>.keepLastSuccessWithError(): Flow<Pair<Result<T>?, Throwable?>> = flow {
		var lastSuccess: Result<T>? = null
		collect { result ->
			if (result.isSuccess) {
				lastSuccess = result
				emit(result to null)
			} else {
				emit(lastSuccess to result.exceptionOrNull())
			}
		}
	}

	fun selectMessageFolder(folder: MessageFolder) {
		_selectedMessage.value = null
		_selectedFolder.value = folder
	}

	fun refreshMessages() {
		_refreshTrigger.value++
	}

	fun refreshAll() {
		_refreshTrigger.value++
		if (_selectedMessage.value != null) {
			_detailsRefreshTrigger.value++
		}
	}

	fun loadComposerMetadata() = viewModelScope.launch {
		val user = requireActiveUser()
		if (user.isAnonymous) {
			_permissions.value = MessagingPermissions(canSend = false)
			_recipients.value = emptyList()
			return@launch
		}
		_isLoadingRecipients.value = true
		_sendMessageError.value = null
		runCatching {
			val perms = directMessageRepository.getPermissions(user)
			var list = directMessageRepository.getRecipients(user)
			if (list.isEmpty()) {
				val existingMsgs = (messagesState.value as? MessagesUiState.Success)?.messages.orEmpty()
				val seen = HashSet<Long>()
				list = existingMsgs.mapNotNull { msg ->
					val sender = (msg as? Message.Direct)?.sender ?: return@mapNotNull null
					val senderName = sender.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
					if (sender.id <= 0L || !seen.add(sender.id)) return@mapNotNull null
					MessageRecipientOption(
						id = sender.id,
						displayName = senderName,
						type = "PERSON",
						avatarUrl = sender.avatarUrl,
					)
				}.sortedBy { it.displayName.lowercase() }
			}
			_permissions.value = perms.copy(canSend = perms.canSend || list.isNotEmpty())
			_recipients.value = list
		}
		_isLoadingRecipients.value = false
	}

	fun clearSendMessageError() {
		_sendMessageError.value = null
	}

	fun clearAttachmentError() {
		_attachmentError.value = null
	}

	private fun loadPermissionsIfNeeded() = viewModelScope.launch {
		val user = requireActiveUser()
		if (user.isAnonymous) return@launch
		if (_permissions.value.maxFileSizeBytes != null && _permissions.value.maxFileCount != null) return@launch
		runCatching { directMessageRepository.getPermissions(user) }
			.onSuccess { perms -> _permissions.value = perms }
	}

	fun downloadAttachment(
		attachment: Attachment,
		attachmentKey: String,
		onDownloaded: (File) -> Unit,
	) = viewModelScope.launch {
		val user = requireActiveUser()
		_downloadingAttachmentKey.value = attachmentKey
		_attachmentError.value = null
		try {
			directMessageRepository.downloadAttachment(user, attachment).fold(
				onSuccess = { file -> onDownloaded(file) },
				onFailure = { error ->
					_attachmentError.value = error.message ?: "Could not download attachment"
				},
			)
		} finally {
			if (_downloadingAttachmentKey.value == attachmentKey) {
				_downloadingAttachmentKey.value = null
			}
		}
	}

	fun sendNewMessage(
		recipientIds: List<Long>,
		subject: String,
		content: String,
		allowReplies: Boolean,
		attachments: List<OutgoingAttachment> = emptyList(),
		onSuccess: () -> Unit = {},
	) = viewModelScope.launch {
		val user = requireActiveUser()
		_isSendingMessage.value = true
		_sendMessageError.value = null
		val result = directMessageRepository.sendMessage(
			user = user,
			recipientIds = recipientIds,
			subject = subject,
			content = content,
			allowReplies = allowReplies,
			attachments = attachments,
		)
		_isSendingMessage.value = false
		result.fold(
			onSuccess = {
				_refreshTrigger.value++
				onSuccess()
			},
			onFailure = { error ->
				_sendMessageError.value = error.message ?: "Failed to send message"
			}
		)
	}

	fun replyToMessage(
		messageId: Long,
		content: String,
		attachments: List<OutgoingAttachment> = emptyList(),
		onSuccess: () -> Unit = {},
	) = viewModelScope.launch {
		val user = requireActiveUser()
		_isSendingMessage.value = true
		_sendMessageError.value = null
		val result = directMessageRepository.replyToMessage(
			user = user,
			messageId = messageId,
			content = content,
			attachments = attachments,
		)
		_isSendingMessage.value = false
		result.fold(
			onSuccess = {
				_detailsRefreshTrigger.value++
				_refreshTrigger.value++
				onSuccess()
			},
			onFailure = { error ->
				_sendMessageError.value = error.message ?: "Failed to send reply"
			}
		)
	}

	fun deleteMessage(messageId: Long) = viewModelScope.launch {
		val user = requireActiveUser()
		_isSendingMessage.value = true
		_sendMessageError.value = null
		val result = directMessageRepository.deleteMessage(user, messageId)
		_isSendingMessage.value = false
		result.fold(
			onSuccess = {
				_selectedMessage.value = null
				_refreshTrigger.value++
			},
			onFailure = { error ->
				_sendMessageError.value = error.message ?: "Failed to delete message"
			}
		)
	}

	fun onMessageClicked(message: Message) {
		_detailsRefreshTrigger.value = 0
		_sendMessageError.value = null
		_attachmentError.value = null
		_selectedMessage.value = message
		if (message is Message.Direct) {
			loadPermissionsIfNeeded()
		}
	}

	fun onMessageDismiss() {
		_sendMessageError.value = null
		_attachmentError.value = null
		_selectedMessage.value = null
	}

	fun onMessageReply() {
		_selectedMessage.value = null
	}

	fun onMessageDelete() {
		val id = (_selectedMessage.value as? Message.Direct)?.directMessage?.id
		if (id != null) {
			deleteMessage(id)
		} else {
			_selectedMessage.value = null
		}
	}

	fun addCustomHomework(subject: Element?, endDate: LocalDate, text: String) = viewModelScope.launch {
		val user = requireActiveUser()
		val today = clock.todayIn(zone)
		customHomeworkRepository.addCustomHomework(user.id, subject, today, endDate, text)
		runCatching { homeworkNotificationService.syncHomeworkRemindersForUser(user) }
	}

	fun toggleCustomHomework(homeworkId: Long, completed: Boolean) = viewModelScope.launch {
		val user = requireActiveUser()
		customHomeworkRepository.setCompleted(user.id, homeworkId, completed)
		runCatching { homeworkNotificationService.syncHomeworkRemindersForUser(user) }
	}

	fun deleteCustomHomework(homeworkId: Long) = viewModelScope.launch {
		val user = requireActiveUser()
		customHomeworkRepository.deleteCustomHomework(user.id, homeworkId)
		runCatching { homeworkNotificationService.syncHomeworkRemindersForUser(user) }
	}
}
