package com.sapuseven.untis.core.data.di

import com.sapuseven.untis.core.data.edupage.EdupageDirectMessageRepository
import com.sapuseven.untis.core.data.edupage.EdupageInfoCenterRepository
import com.sapuseven.untis.core.data.edupage.EdupageLoginRepository
import com.sapuseven.untis.core.data.edupage.EdupageSchoolRepository
import com.sapuseven.untis.core.data.edupage.EdupageTimetableRepository
import com.sapuseven.untis.core.data.repository.CustomHomeworkRepositoryImpl
import com.sapuseven.untis.core.data.repository.GenericRoomFinderRepository
import com.sapuseven.untis.core.data.repository.UntisElementRepository
import com.sapuseven.untis.core.data.repository.UntisSchoolYearRepository
import com.sapuseven.untis.core.data.repository.UserProfileRepositoryImpl
import com.sapuseven.untis.core.data.repository.UserRepositoryImpl
import com.sapuseven.untis.core.domain.repository.CustomHomeworkRepository
import com.sapuseven.untis.core.domain.repository.DirectMessageRepository
import com.sapuseven.untis.core.domain.repository.ElementRepository
import com.sapuseven.untis.core.domain.repository.InfoCenterRepository
import com.sapuseven.untis.core.domain.repository.LoginRepository
import com.sapuseven.untis.core.domain.repository.RoomFinderRepository
import com.sapuseven.untis.core.domain.repository.SchoolRepository
import com.sapuseven.untis.core.domain.repository.SchoolYearRepository
import com.sapuseven.untis.core.domain.repository.TimetableRepository
import com.sapuseven.untis.core.domain.repository.UserProfileRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent


@Module
@InstallIn(SingletonComponent::class)
internal interface RepositoryModule {
	@Binds
	fun bindUserRepository(
		impl: UserRepositoryImpl,
	): UserRepository

	@Binds
	fun bindTimetableRepository(
		impl: EdupageTimetableRepository,
	): TimetableRepository

	@Binds
	fun bindSchoolRepository(
		impl: EdupageSchoolRepository,
	): SchoolRepository

	@Binds
	fun bindAuthRepository(
		impl: EdupageLoginRepository,
	): LoginRepository

	@Binds
	fun bindElementRepository(
		impl: UntisElementRepository,
	): ElementRepository

	@Binds
	fun bindSchoolYearRepository(
		impl: UntisSchoolYearRepository,
	): SchoolYearRepository

	@Binds
	fun bindRoomFinderRepository(
		impl: GenericRoomFinderRepository,
	): RoomFinderRepository

	@Binds
	fun bindInfoCenterRepository(
		impl: EdupageInfoCenterRepository,
	): InfoCenterRepository

	@Binds
	fun bindDirectMessagesRepository(
		impl: EdupageDirectMessageRepository,
	): DirectMessageRepository

	@Binds
	fun bindUserProfileRepository(
		impl: UserProfileRepositoryImpl,
	): UserProfileRepository

	@Binds
	fun bindCustomHomeworkRepository(
		impl: CustomHomeworkRepositoryImpl,
	): CustomHomeworkRepository
}
