/**
 * Module {@code appointment}. The root package is its public interface; the sub-packages
 * {@code api}, {@code application}, {@code domain} and {@code infrastructure} are internal.
 */
@ApplicationModule(allowedDependencies = { "catalog", "barber", "customer" })
package com.guille.peluqueria.appointment;

import org.springframework.modulith.ApplicationModule;
