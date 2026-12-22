package com.bhc.sandesi.di

import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.reminder.AlarmManagerReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds the domain's [ReminderScheduler] to the AlarmManager implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {
    @Binds abstract fun reminderScheduler(impl: AlarmManagerReminderScheduler): ReminderScheduler
}
