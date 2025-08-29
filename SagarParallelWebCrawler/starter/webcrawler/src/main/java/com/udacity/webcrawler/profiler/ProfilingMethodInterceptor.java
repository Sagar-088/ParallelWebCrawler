package com.udacity.webcrawler.profiler;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Objects;


final class ProfilingMethodInterceptor implements InvocationHandler {

    private final Clock clock;
    private final Object delegate;
    private final ZonedDateTime startTime;
    private final ProfilingState state;

    ProfilingMethodInterceptor(Clock clock, Object delegate, ProfilingState state, ZonedDateTime startTime) {
        this.clock = Objects.requireNonNull(clock, "clock must not be empty");
        this.delegate = delegate;
        this.state = state;
        this.startTime = startTime;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        //determine method is annotated with profile annotation.
        boolean isProfiled = method.isAnnotationPresent(Profiled.class);
        return isProfiled ? profiledInvocation(method, args) : standardInvocation(method, args);
    }


    private Object standardInvocation(Method method, Object[] args) throws Throwable {
        try {
            Object rES = method.invoke(delegate, args);
            return rES;
        }  catch (IllegalAccessException excep) {

            throw new RuntimeException(excep);
        } catch (InvocationTargetException excep) {
            throw excep.getTargetException();
        }
    }


    private Object profiledInvocation(Method method, Object[] args) throws Throwable {

        Instant st = clock.instant();


        try {
            Object rES = method.invoke(delegate, args);
            return rES;
        } catch (InvocationTargetException excep) {
            throw excep.getTargetException();
        } catch (IllegalAccessException excep) {
            throw new RuntimeException(excep);
        } catch (Throwable thr) {
            throw thr;
        } finally {
            recordInvocation(method, st);
        }


    }


    private void recordInvocation(Method method, Instant st) {

        Duration duratION = Duration.between(st, clock.instant());
        long thrId = Thread.currentThread().getId();
        state.record(delegate.getClass(), method, duratION, thrId);
    }

}
