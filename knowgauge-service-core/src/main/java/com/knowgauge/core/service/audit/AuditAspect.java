package com.knowgauge.core.service.audit;

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.knowgauge.core.model.AuditedObject;
import com.knowgauge.core.model.enums.AuditAction;

/**
 * Writes an audit event for each object an {@link Audited} service method receives (ADR024), in the method's
 * transaction, so the change and its event are saved together or not at all. Runs inside the transaction advice, which
 * {@code TransactionConfig} puts one step before this one.
 */
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class AuditAspect {

	private final AuditEventWriter writer;

	public AuditAspect(AuditEventWriter writer) {
		this.writer = writer;
	}

	/** An object the method received, with its state before the call: the method may change the object itself. */
	private record Received(AuditedObject object, AuditState before) {
	}

	@Around("@annotation(audited)")
	public Object record(ProceedingJoinPoint call, Audited audited) throws Throwable {
		boolean created = audited.value() == AuditAction.CREATE;
		List<Received> received = Stream.of(call.getArgs())
				.flatMap(arg -> arg instanceof Collection<?> many ? many.stream() : Stream.ofNullable(arg))
				.filter(AuditedObject.class::isInstance).map(AuditedObject.class::cast)
				.map(object -> new Received(object, created ? null : AuditState.of(object))).toList();
		if (received.isEmpty()) {
			throw new IllegalStateException(call.getSignature() + " is @Audited but received no AuditedObject.");
		}
		if (!TransactionSynchronizationManager.isActualTransactionActive()) {
			throw new IllegalStateException(call.getSignature() + " is @Audited but runs without a transaction.");
		}

		Object result = call.proceed();

		if (Boolean.FALSE.equals(result)) {
			return result;
		}
		for (Received r : received) {
			AuditedObject now = received.size() == 1 && result instanceof AuditedObject returned ? returned : r.object();
			writer.write(audited.value(), now, r.before());
		}
		return result;
	}
}
