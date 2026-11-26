/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.event;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import net.caesar.client.event.EventPriority;
import net.caesar.client.event.Stage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Retention(value=RetentionPolicy.RUNTIME)
@Target(value={ElementType.METHOD})
@Environment(value=EnvType.CLIENT)
public @interface EventHandler {
    public EventPriority priority() default EventPriority.NORMAL;

    public Stage stage() default Stage.PRE;
}
