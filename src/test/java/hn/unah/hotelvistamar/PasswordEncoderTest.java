package hn.unah.hotelvistamar;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

/** RNF-01: las contraseñas se guardan cifradas y nunca en texto plano. */
class PasswordEncoderTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    @Test
    void laContrasenaCifradaNoEsIgualAlTextoPlano() {
        String hash = encoder.encode("Recep2026*");
        assertNotEquals("Recep2026*", hash);
        assertTrue(hash.startsWith("$2a$10$"));
    }

    @Test
    void laContrasenaCorrectaCoincideYLaIncorrectaNo() {
        String hash = encoder.encode("Recep2026*");
        assertTrue(encoder.matches("Recep2026*", hash));
        assertFalse(encoder.matches("otraClave", hash));
    }
}
