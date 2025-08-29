package com.udacity.webcrawler.profiler;

import javax.inject.Inject;
import java.io.IOException;
import java.io.Writer;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Objects;

import static java.nio.file.StandardOpenOption.APPEND;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME;


final class ProfilerImpl implements Profiler {

    private final Clock clock;
    private final ZonedDateTime startTime;
    private final ProfilingState state = new ProfilingState();


    @Inject
    ProfilerImpl(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must be empty");
        this.startTime = ZonedDateTime.now(clock);
    }

    @Override
    public <T> T wrap(Class<T> klass, T delegate) {
        Objects.requireNonNull(klass, "class must be empty");
        validateProfiledMethods(klass);

        Object prOxy = Proxy.newProxyInstance(
                ProfilerImpl.class.getClassLoader(),
                new Class[]{klass},
                (proxyObj, method, args) ->
                        new ProfilingMethodInterceptor(clock, delegate, state, startTime)
                                .invoke(proxyObj, method, args)
        );

        return klass.cast(prOxy);
    }

    private void validateProfiledMethods(Class<?> klass) {
        boolean hProfileM = hProfileM(klass);
        if (!hProfileM) {
            throw new IllegalArgumentException(klass.getName() + " must have profile method.");
        }
    }

    private boolean hProfileM(Class<?> klass) {
        return Arrays.stream(klass.getDeclaredMethods())
                .anyMatch(method -> method.isAnnotationPresent(Profiled.class));
    }



    @Override
    public void writeData(Writer wriTE) throws IOException {
        wriTE.write("run in" + RFC_1123_DATE_TIME.format(startTime));
        wriTE.write(System.lineSeparator());
        state.write(wriTE);
        wriTE.write(System.lineSeparator());
    }

    @Override
    public void writeData(Path path) {
        Objects.requireNonNull(path, "Path must not be empty");

        try (Writer wriTE = Files.newBufferedWriter(path, StandardCharsets.UTF_8, CREATE, APPEND)) {
            writeData(wriTE);
            wriTE.flush();
        } catch (IOException excep) {
            excep.printStackTrace();
        }
    }
}
