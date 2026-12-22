package com.bhc.sandesi.di

import android.content.Context
import com.bhc.sandesi.domain.calendar.CalendarRemote
import com.bhc.sandesi.domain.calendar.CalendarSync
import com.bhc.sandesi.domain.matching.PaymentMatcher
import com.bhc.sandesi.domain.parser.MessageParser
import com.bhc.sandesi.domain.parser.ParserRuleLoader
import com.bhc.sandesi.domain.parser.RuleBasedMessageParser
import com.bhc.sandesi.domain.parser.RuleSetSelector
import com.bhc.sandesi.domain.payment.PaymentLifecycleListener
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.repository.SmsRepository
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.domain.repository.TransactionRepository
import com.bhc.sandesi.domain.usecase.CompletePaymentUseCase
import com.bhc.sandesi.domain.usecase.DeletePaymentUseCase
import com.bhc.sandesi.domain.usecase.ImportSmsHistoryUseCase
import com.bhc.sandesi.domain.usecase.ProcessIncomingMessageUseCase
import com.bhc.sandesi.domain.usecase.SchedulePaymentUseCase
import com.bhc.sandesi.domain.usecase.UpdatePaymentUseCase
import com.bhc.sandesi.rules.rulesOverrideFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Builds the pure-Kotlin `:domain` objects. They cannot use `@Inject` themselves because the
 * domain module must not depend on Hilt/Android, so the app module wires them here.
 */
@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

    // Rules load once at start from the bundled JSON, or from a newer downloaded file (see RemoteRulesWorker).
    @Provides
    @Singleton
    fun provideMessageParser(@ApplicationContext context: Context): MessageParser {
        val override = rulesOverrideFile(context).takeIf { it.exists() }?.readText()
        return RuleBasedMessageParser(RuleSetSelector.choose(ParserRuleLoader.loadDefault(), override))
    }

    @Provides
    fun providePaymentMatcher(): PaymentMatcher = PaymentMatcher()

    @Provides
    @Singleton
    fun provideCalendarSync(
        remote: CalendarRemote,
        payments: ScheduledPaymentRepository,
        state: SyncStateStore,
    ) = CalendarSync(remote, payments) { state.calendarConnected.first() } // enabled only while the user is connected

    // Every payment use case reports to this listener, which today mirrors changes to Google Calendar.
    @Provides
    fun provideLifecycleListener(calendarSync: CalendarSync): PaymentLifecycleListener = calendarSync

    @Provides
    fun provideCompletePayment(
        payments: ScheduledPaymentRepository,
        reminders: ReminderScheduler,
        listener: PaymentLifecycleListener,
    ) = CompletePaymentUseCase(payments, reminders, listener = listener)

    @Provides
    fun provideSchedulePayment(
        payments: ScheduledPaymentRepository,
        reminders: ReminderScheduler,
        listener: PaymentLifecycleListener,
    ) = SchedulePaymentUseCase(payments, reminders, listener)

    @Provides
    fun provideUpdatePayment(
        payments: ScheduledPaymentRepository,
        reminders: ReminderScheduler,
        listener: PaymentLifecycleListener,
    ) = UpdatePaymentUseCase(payments, reminders, listener)

    @Provides
    fun provideDeletePayment(
        payments: ScheduledPaymentRepository,
        reminders: ReminderScheduler,
        listener: PaymentLifecycleListener,
    ) = DeletePaymentUseCase(payments, reminders, listener)

    @Provides
    fun provideProcessIncomingMessage(
        parser: MessageParser,
        transactions: TransactionRepository,
        payments: ScheduledPaymentRepository,
        completePayment: CompletePaymentUseCase,
        matcher: PaymentMatcher,
    ) = ProcessIncomingMessageUseCase(parser, transactions, payments, completePayment, matcher)

    // Reads the existing inbox once to fill the Banking page.
    @Provides
    fun provideImportSmsHistory(
        sms: SmsRepository,
        parser: MessageParser,
        transactions: TransactionRepository,
    ) = ImportSmsHistoryUseCase(sms, parser, transactions)
}
