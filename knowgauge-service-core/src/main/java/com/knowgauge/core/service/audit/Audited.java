package com.knowgauge.core.service.audit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.knowgauge.core.model.enums.AuditAction;

/**
 * Writes what the service method does to the audit log (ADR024). The method receives the object it changes, an
 * {@link com.knowgauge.core.model.AuditedObject} (or a collection of them), <b>as it is before the change</b>;
 * {@link AuditAspect} takes everything else from that object. The state after the change is the returned object, or the
 * received one when the method returns something else. A method that returns {@code false} changed nothing.
 * <p>
 * The method must run in a transaction and be called through its Spring bean: a call from the same class is not seen.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {

	/** What the method does to the object. */
	AuditAction value();
}
