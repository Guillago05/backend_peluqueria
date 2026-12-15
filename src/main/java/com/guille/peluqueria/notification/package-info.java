/**
 * Module {@code notification}. The root package is its public interface; the sub-packages
 * {@code api}, {@code application}, {@code domain} and {@code infrastructure} are internal.
 */
@ApplicationModule(allowedDependencies = { "appointment", "customer" })
package com.guille.peluqueria.notification;

import org.springframework.modulith.ApplicationModule;
