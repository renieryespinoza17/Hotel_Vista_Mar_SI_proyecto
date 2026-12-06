package hn.unah.hotelvistamar.soporte;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Optional;

/**
 * Repositorios falsos para las pruebas, sin Mockito ni base de datos.
 * (Mockito no funciona con Java 26 todavía; un Proxy de Java sí.)
 * Solo responden findById con los objetos del mapa; cualquier otro método falla para avisar.
 */
public final class Falsos {

    private Falsos() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T repositorio(Class<T> tipo, Map<?, ?> porId) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, (proxy, metodo, args) -> switch (metodo.getName()) {
            case "findById" -> Optional.ofNullable(porId.get(args[0]));
            case "toString" -> "Falso " + tipo.getSimpleName();
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> throw new UnsupportedOperationException(tipo.getSimpleName() + "." + metodo.getName() + " no está simulado en la prueba");
        });
    }
}
