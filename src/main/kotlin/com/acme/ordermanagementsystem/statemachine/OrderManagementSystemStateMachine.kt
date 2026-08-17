package com.acme.ordermanagementsystem.statemachine

import com.acme.ordermanagementsystem.domain.Order
import com.acme.ordermanagementsystem.domain.OrderStatus
import com.acme.ordermanagementsystem.dto.OrderRequestDto
import com.acme.ordermanagementsystem.dto.OrderResponseDto
import com.acme.ordermanagementsystem.repository.OrderRepository
import com.acme.ordermanagementsystem.service.OrderValidator
import com.acme.ordermanagementsystem.service.ValidationException
import java.time.Instant
import java.util.UUID

/**
 * State machine for the Order submission flow.
 *
 * Reachable states in this service:
 *   IN_ORDER  -> valid order persisted (201)
 *   REJECTED  -> validation failure (400, non-persisted conceptual outcome)
 *   FAILED    -> persistence/infrastructure error (500)
 *
 * IN_PROGRESS and COMPLETED belong to downstream lifecycle processing and are
 * modeled here for completeness but are not produced by the submit flow.
 */
class OrderManagementSystemStateMachine(
    private val validator: OrderValidator,
    private val orderRepository: OrderRepository
) {

    /**
     * Enumerates every state in the overall order lifecycle.
     * Mirrors [OrderStatus] plus the conceptual INITIAL entry state.
     */
    enum class State {
        INITIAL,
        IN_ORDER,
        IN_PROGRESS,
        COMPLETED,
        REJECTED,
        FAILED;

        companion object {
            /** Maps a persisted [OrderStatus] to its state-machine [State]. */
            fun from(status: OrderStatus): State = when (status) {
                OrderStatus.IN_ORDER -> IN_ORDER
                OrderStatus.IN_PROGRESS -> IN_PROGRESS
                OrderStatus.COMPLETED -> COMPLETED
                OrderStatus.REJECTED -> REJECTED
                OrderStatus.FAILED -> FAILED
            }
        }
    }

    /**
     * Result of attempting a transition out of the INITIAL state.
     */
    sealed class TransitionResult {

        /** The state entered as a result of this transition. */
        abstract val state: State

        /** valid_order -> IN_ORDER (201). Carries the persisted order. */
        data class Accepted(
            val response: OrderResponseDto
        ) : TransitionResult() {
            override val state: State = State.IN_ORDER
        }

        /** Validation failure -> REJECTED (400). Not persisted. */
        data class Rejected(
            val reason: String,
            val cause: ValidationException
        ) : TransitionResult() {
            override val state: State = State.REJECTED
        }

        /** Persistence/infrastructure error -> FAILED (500). */
        data class Failed(
            val reason: String,
            val cause: Throwable
        ) : TransitionResult() {
            override val state: State = State.FAILED
        }
    }

    /**
     * Allowed transitions from the INITIAL entry state for this service.
     */
    private val allowedFromInitial: Set<State> = setOf(
        State.IN_ORDER,
        State.REJECTED,
        State.FAILED
    )

    /**
     * Drives the submit flow through the state machine.
     *
     * INITIAL --valid_order--> IN_ORDER (persist, 201)
     * INITIAL --validation_failure--> REJECTED (400, no persistence)
     * INITIAL --persistence_error--> FAILED (500)
     */
    fun submit(request: OrderRequestDto, now: Instant = Instant.now()): TransitionResult {
        // Step 1: validation. Failure => REJECTED (non-persisted).
        val effectiveOrderDate: Instant = try {
            validator.validate(request, now)
        } catch (ex: ValidationException) {
            return transitionTo(TransitionResult.Rejected(ex.message ?: "Validation failed", ex))
        }

        // Step 2: build + persist. Failure => FAILED.
        return try {
            val order = buildOrder(request, effectiveOrderDate, now)
            val persisted = orderRepository.save(order)
            transitionTo(TransitionResult.Accepted(toResponse(persisted)))
        } catch (ex: Exception) {
            transitionTo(TransitionResult.Failed(ex.message ?: "Persistence failure", ex))
        }
    }

    private fun buildOrder(
        request: OrderRequestDto,
        effectiveOrderDate: Instant,
        now: Instant
    ): Order {
        val productName = requireField(request.productName, "productName")
        val productPrice = requireField(request.productPrice, "productPrice")
        val quantity = requireField(request.quantity, "quantity")
        val provisioningDate = requireField(request.provisioningDate, "provisioningDate")

        return Order(
            orderId = UUID.randomUUID(),
            productName = productName,
            productPrice = productPrice,
            quantity = quantity,
            orderDate = effectiveOrderDate,
            provisioningDate = provisioningDate,
            status = OrderStatus.IN_ORDER
        )
    }

    private fun <T> requireField(value: T?, name: String): T =
        value ?: throw IllegalStateException("Missing required field after validation: $name")

    private fun toResponse(order: Order): OrderResponseDto =
        OrderResponseDto(
            orderId = order.orderId,
            productName = order.productName,
            productPrice = order.productPrice,
            quantity = order.quantity,
            orderDate = order.orderDate,
            provisioningDate = order.provisioningDate,
            status = order.status
        )

    /**
     * Validates the target state is reachable from INITIAL before returning it.
     */
    private fun transitionTo(result: TransitionResult): TransitionResult {
        check(result.state in allowedFromInitial) {
            "Illegal transition from INITIAL to ${result.state}"
        }
        return result
    }
}
