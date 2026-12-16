package app.parus;

import java.lang.reflect.Method;

/** Вызов методов, появившихся после API 23. */
class Ref {
    static Object call(Object o, String m, Class<?>[] t, Object... a) {
        try { Method x = (o instanceof Class ? (Class<?>) o : o.getClass()).getMethod(m, t); return x.invoke(o instanceof Class ? null : o, a); }
        catch (Throwable e) { return null; }
    }
    static Object callOn(Class<?> c, Object o, String m, Class<?>[] t, Object... a) {
        try { return c.getMethod(m, t).invoke(o, a); } catch (Throwable e) { return null; }
    }
}
