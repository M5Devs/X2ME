package androidx.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** X2ME no-op shim for the AndroidX annotation. */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.METHOD, ElementType.PARAMETER, ElementType.FIELD,
		ElementType.LOCAL_VARIABLE, ElementType.TYPE_USE})
public @interface Nullable {
}
