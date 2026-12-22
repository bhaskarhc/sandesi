package com.bhc.sandesi.di

import com.bhc.sandesi.domain.matching.PaymentMatcher
import com.bhc.sandesi.domain.parser.MessageParser
import com.bhc.sandesi.domain.parser.ParserRuleLoader
import com.bhc.sandesi.domain.parser.RuleBasedMessageParser
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.repository.TransactionRepository
import com.bhc.sandesi.domain.usecase.CompletePaymentUseCase
import com.bhc.sandesi.domain.usecase.ProcessIncomingMessageUseCase
import com.bhc.sandesi.domain.usecase.SchedulePaymentUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Builds the pure-Kotlin `:domain` objects. They cannot use `@Inject` themselves because the
 * domain module must not depend on Hilt/Android, so the app module wires them here.
 */
@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

    // Rules load once from the bundled JSON; Remote Config updates will replace this provider later.
    @Provides
    @Singleton
    fun provideMessageParser(): MessageParser = RuleBasedMessageParser(ParserRuleLoader.loadDefault())

    @Provides
    fun providePaymentMatcher(): PaymentMatcher = PaymentMatcher()

    @Provides
    fun provideCompletePayment(
        payments: ScheduledPaymentRepository,
        reminders: ReminderScheduler,
    ) = CompletePaymentUseCase(payments, reminders)

    @Provides
    fun provideSchedulePayment(
        payments: ScheduledPaymentRepository,
        reminders: ReminderScheduler,
    ) = SchedulePaymentUseCase(payments, reminders)

    @Provides
    fun provideProcessIncomingMessage(
        parser: MessageParser,
        transactions: TransactionRepository,
        payments: ScheduledPaymentRepository,
        completePayment: CompletePaymentUseCase,
        matcher: PaymentMatcher,
    ) = ProcessIncomingMessageUseCase(parser, transactions, payments, completePayment, matcher)
}
