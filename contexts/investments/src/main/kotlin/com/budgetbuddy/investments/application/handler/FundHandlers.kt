package com.budgetbuddy.investments.application.handler

import java.time.Clock
import java.time.LocalDate

import com.budgetbuddy.investments.application.command.ChangeFundCommand
import com.budgetbuddy.investments.application.command.CorrectOrderCommand
import com.budgetbuddy.investments.application.command.CreateFundCommand
import com.budgetbuddy.investments.application.command.DeleteOrderCommand
import com.budgetbuddy.investments.application.command.DeletePriceCommand
import com.budgetbuddy.investments.application.command.LoadPricesCommand
import com.budgetbuddy.investments.application.command.RecordOrderCommand
import com.budgetbuddy.investments.application.port.InvestmentsView
import com.budgetbuddy.investments.domain.aggregate.Fund
import com.budgetbuddy.investments.domain.aggregate.FundError
import com.budgetbuddy.investments.domain.policy.Isin
import com.budgetbuddy.investments.domain.repository.FundRepository
import com.budgetbuddy.investments.events.FundDetails
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map

/** The problem with paying from [accountId], or null. */
private suspend fun InvestmentsView.problemWith(
    accountId: AccountId,
    userId: UserId,
): FundError? {
    val account = account(accountId)
    return when {
        account == null || account.userId != userId || !account.isForInvestments -> FundError.AccountNotFound
        account.isArchived -> FundError.AccountArchived
        else -> null
    }
}

private suspend fun InvestmentsView.hasIsin(
    userId: UserId,
    details: FundDetails,
    except: FundId,
): Boolean = funds(userId).any { it.fundId != except && it.details.isin == Isin.valid(details.isin) }

/** The fund, only if it belongs to [userId]. */
private suspend fun FundRepository.loadOwned(
    id: FundId,
    userId: UserId,
): Fund? = load(id)?.takeIf { it.userId == userId }

class CreateFundHandler(
    private val funds: FundRepository,
    private val view: InvestmentsView,
) : CommandHandler<CreateFundCommand, FundError> {
    override val commandType = CreateFundCommand::class

    override suspend fun handle(command: CreateFundCommand): Outcome<FundError, Unit> {
        if (command.currency != Currency.EUR) return Outcome.Failure(FundError.NotInEuros)
        if (funds.load(command.fundId) != null) return Outcome.Failure(FundError.AlreadyExists)
        view.problemWith(command.details.accountId, command.userId)?.let { return Outcome.Failure(it) }
        if (view.hasIsin(command.userId, command.details, command.fundId)) return Outcome.Failure(FundError.IsinTaken)
        return Fund.create(command.fundId, command.userId, command.details).map { funds.save(it) }
    }
}

class ChangeFundHandler(
    private val funds: FundRepository,
    private val view: InvestmentsView,
) : CommandHandler<ChangeFundCommand, FundError> {
    override val commandType = ChangeFundCommand::class

    override suspend fun handle(command: ChangeFundCommand): Outcome<FundError, Unit> {
        val fund = funds.loadOwned(command.fundId, command.userId) ?: return Outcome.Failure(FundError.NotFound)
        if (command.details.accountId != fund.details.accountId) {
            view.problemWith(command.details.accountId, command.userId)?.let { return Outcome.Failure(it) }
        }
        if (view.hasIsin(command.userId, command.details, command.fundId)) return Outcome.Failure(FundError.IsinTaken)
        return fund.change(command.details).map { funds.save(fund) }
    }
}

class RecordOrderHandler(
    private val funds: FundRepository,
    private val view: InvestmentsView,
    private val clock: Clock,
) : CommandHandler<RecordOrderCommand, FundError> {
    override val commandType = RecordOrderCommand::class

    override suspend fun handle(command: RecordOrderCommand): Outcome<FundError, Unit> {
        val fund = funds.loadOwned(command.fundId, command.userId) ?: return Outcome.Failure(FundError.NotFound)
        view.problemWith(fund.details.accountId, command.userId)?.let { return Outcome.Failure(it) }
        return fund
            .recordOrder(command.orderId, command.details, LocalDate.now(clock), command.evenIfRepeated)
            .map { funds.save(fund) }
    }
}

/** The balance of an archived account does not change, so neither do the orders it paid. */
private suspend fun InvestmentsView.paidFromArchived(
    fund: Fund,
    orderId: OrderId,
): Boolean = fund.accountOf(orderId)?.let { account(it) }?.isArchived == true

class CorrectOrderHandler(
    private val funds: FundRepository,
    private val view: InvestmentsView,
    private val clock: Clock,
) : CommandHandler<CorrectOrderCommand, FundError> {
    override val commandType = CorrectOrderCommand::class

    override suspend fun handle(command: CorrectOrderCommand): Outcome<FundError, Unit> {
        val fund = funds.loadOwned(command.fundId, command.userId) ?: return Outcome.Failure(FundError.NotFound)
        if (view.paidFromArchived(fund, command.orderId)) return Outcome.Failure(FundError.AccountArchived)
        return fund
            .correctOrder(command.orderId, command.details, LocalDate.now(clock))
            .map { funds.save(fund) }
    }
}

class DeleteOrderHandler(
    private val funds: FundRepository,
    private val view: InvestmentsView,
) : CommandHandler<DeleteOrderCommand, FundError> {
    override val commandType = DeleteOrderCommand::class

    override suspend fun handle(command: DeleteOrderCommand): Outcome<FundError, Unit> {
        val fund = funds.loadOwned(command.fundId, command.userId) ?: return Outcome.Failure(FundError.NotFound)
        if (view.paidFromArchived(fund, command.orderId)) return Outcome.Failure(FundError.AccountArchived)
        return fund.deleteOrder(command.orderId).map { funds.save(fund) }
    }
}

class LoadPricesHandler(
    private val funds: FundRepository,
    private val clock: Clock,
) : CommandHandler<LoadPricesCommand, FundError> {
    override val commandType = LoadPricesCommand::class

    override suspend fun handle(command: LoadPricesCommand): Outcome<FundError, Unit> {
        val changed =
            command.prices.map { (fundId, prices) ->
                val fund = funds.loadOwned(fundId, command.userId) ?: return Outcome.Failure(FundError.NotFound)
                val outcome = fund.loadPrices(prices, LocalDate.now(clock))
                if (outcome is Outcome.Failure) return outcome
                fund
            }
        changed.forEach { funds.save(it) }
        return Outcome.Success(Unit)
    }
}

class DeletePriceHandler(
    private val funds: FundRepository,
) : CommandHandler<DeletePriceCommand, FundError> {
    override val commandType = DeletePriceCommand::class

    override suspend fun handle(command: DeletePriceCommand): Outcome<FundError, Unit> {
        val fund = funds.loadOwned(command.fundId, command.userId) ?: return Outcome.Failure(FundError.NotFound)
        return fund.deletePrice(command.date).map { funds.save(fund) }
    }
}
