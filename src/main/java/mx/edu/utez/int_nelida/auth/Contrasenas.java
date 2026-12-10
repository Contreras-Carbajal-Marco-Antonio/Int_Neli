package mx.edu.utez.int_nelida.auth; // Paquete de las clases de inicio de sesión

import javax.crypto.SecretKeyFactory; // Fábrica que calcula el hash PBKDF2
import javax.crypto.spec.PBEKeySpec; // Datos de entrada del PBKDF2 (contraseña, sal, iteraciones)
import java.security.GeneralSecurityException; // Error general de criptografía
import java.security.MessageDigest; // Permite comparar hashes en tiempo constante
import java.security.SecureRandom; // Generador de números aleatorios seguro
import java.util.Base64; // Convierte bytes a texto Base64 y viceversa

/**
 * Hash de contraseñas con PBKDF2-HMAC-SHA256 (incluido en Java, sin librerías extra).
 *
 * Formato guardado en la BD:  pbkdf2_sha256$iteraciones$salBase64$hashBase64
 *
 * Para generar el hash de una contraseña nueva (por ejemplo para un UPDATE en MySQL):
 *   java -cp target/classes mx.edu.utez.int_nelida.auth.Contrasenas "miContraseña"
 */
public final class Contrasenas { // Clase utilitaria para cifrar y verificar contraseñas

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256"; // Algoritmo de Java que se usa
    private static final String PREFIJO = "pbkdf2_sha256"; // Prefijo que identifica el formato guardado
    private static final int ITERACIONES = 120_000; // Veces que se repite el cálculo (lo hace lento para atacantes)
    private static final int BYTES_SAL = 16; // Tamaño de la sal en bytes
    private static final int BITS_HASH = 256; // Tamaño del hash en bits

    private static final SecureRandom RANDOM = new SecureRandom(); // Generador aleatorio para crear la sal

    private Contrasenas() {} // Constructor privado: solo métodos estáticos

    /** Genera el hash (con sal aleatoria) de una contraseña. */
    public static String generar(String contrasena) { // Genera el hash de una contraseña nueva
        byte[] sal = new byte[BYTES_SAL]; // Arreglo para la sal
        RANDOM.nextBytes(sal); // Llena la sal con bytes aleatorios
        byte[] hash = pbkdf2(contrasena.toCharArray(), sal, ITERACIONES); // Calcula el hash de la contraseña con esa sal
        Base64.Encoder b64 = Base64.getEncoder(); // Codificador Base64
        return PREFIJO + "$" + ITERACIONES + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(hash); // Arma el texto: prefijo$iteraciones$sal$hash
    }

    /** Compara una contraseña escrita contra el hash guardado, en tiempo constante. */
    public static boolean verificar(String contrasena, String guardado) { // Revisa si una contraseña coincide con el hash guardado
        if (contrasena == null || guardado == null) return false; // Sin contraseña o sin hash no coincide
        String[] partes = guardado.split("\\$"); // Separa el texto guardado por el símbolo $
        if (partes.length != 4 || !PREFIJO.equals(partes[0])) return false; // Si no tiene el formato esperado no coincide
        try { // Intenta leer las partes
            int iteraciones = Integer.parseInt(partes[1]); // Número de iteraciones guardado
            byte[] sal = Base64.getDecoder().decode(partes[2]); // Sal guardada
            byte[] esperado = Base64.getDecoder().decode(partes[3]); // Hash guardado
            byte[] calculado = pbkdf2(contrasena.toCharArray(), sal, iteraciones); // Calcula el hash de la contraseña escrita con la misma sal
            return MessageDigest.isEqual(esperado, calculado); // Compara ambos hashes en tiempo constante
        } catch (IllegalArgumentException e) { // Si el Base64 o el número no son válidos
            return false; // No coincide
        }
    }

    private static byte[] pbkdf2(char[] contrasena, byte[] sal, int iteraciones) { // Calcula el hash PBKDF2
        try { // Intenta calcularlo
            PBEKeySpec spec = new PBEKeySpec(contrasena, sal, iteraciones, BITS_HASH); // Prepara contraseña, sal, iteraciones y tamaño
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded(); // Obtiene los bytes del hash
        } catch (GeneralSecurityException e) { // Si Java no tiene el algoritmo
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña.", e); // Detiene la operación con un mensaje claro
        }
    }

    /** Utilidad de consola: imprime el hash de la contraseña recibida. */
    public static void main(String[] args) { // Programa de consola para generar hashes
        if (args.length != 1) { // Si no se recibió exactamente una contraseña
            System.err.println("Uso: java mx.edu.utez.int_nelida.auth.Contrasenas \"contraseña\""); // Muestra cómo se usa
            System.exit(1); // Termina con error
        }
        System.out.println(generar(args[0])); // Imprime el hash de la contraseña recibida
    }
}
