package mx.edu.utez.int_nelida.Adicionales; // Paquete de estructuras y algoritmos auxiliares

/**
 * Ordenamiento por mezcla (Merge Sort) implementado a mano, sin Arrays.sort()
 * ni Collections.sort().
 *
 * Complejidad: O(n log n) en todos los casos. Es estable: si dos elementos son
 * "iguales" según el criterio, conservan su orden original.
 */
public class MergeSort { // Clase utilitaria de ordenamiento Merge Sort

    /**
     * Criterio de comparación propio (equivalente a un Comparator, pero hecho por nosotros).
     * Debe regresar un número negativo si a va antes que b, 0 si son iguales
     * y positivo si a va después de b.
     */
    public interface Criterio<T> { // Interfaz para definir cómo comparar dos elementos
        int comparar(T a, T b); // Compara a contra b
    }

    private MergeSort() {} // Constructor privado: no se crean instancias

    // ===================== Versión para int[] =====================

    /** Ordena un arreglo de enteros de forma ascendente o descendente. */
    public static void ordenar(int[] arr, boolean ascendente) { // Punto de entrada para enteros
        if (arr == null || arr.length < 2) return; // Nada que ordenar si es nulo o tiene 0-1 elementos
        mergeSort(arr, 0, arr.length - 1, ascendente); // Ordena todo el arreglo
    }

    private static void mergeSort(int[] arr, int izq, int der, boolean ascendente) { // Divide recursivamente el arreglo
        if (izq < der) { // Si el rango tiene más de un elemento
            int medio = izq + (der - izq) / 2; // Punto medio (evita desbordamiento de izq + der)
            mergeSort(arr, izq, medio, ascendente); // Ordena la mitad izquierda
            mergeSort(arr, medio + 1, der, ascendente); // Ordena la mitad derecha
            mezclar(arr, izq, medio, der, ascendente); // Une ambas mitades ya ordenadas
        }
    }

    private static void mezclar(int[] arr, int izq, int medio, int der, boolean ascendente) { // Mezcla dos mitades ordenadas
        int n1 = medio - izq + 1; // Tamaño de la mitad izquierda
        int n2 = der - medio; // Tamaño de la mitad derecha

        int[] izquierda = new int[n1]; // Arreglo temporal izquierdo
        int[] derecha = new int[n2]; // Arreglo temporal derecho

        for (int i = 0; i < n1; i++) { // Recorre la mitad izquierda
            izquierda[i] = arr[izq + i]; // Copia al temporal izquierdo
        }
        for (int j = 0; j < n2; j++) { // Recorre la mitad derecha
            derecha[j] = arr[medio + 1 + j]; // Copia al temporal derecho
        }

        int i = 0, j = 0, k = izq; // Índices: i izquierda, j derecha, k arreglo original

        while (i < n1 && j < n2) { // Mientras queden elementos en ambas mitades
            // Ascendente: toma el menor primero. Descendente: toma el mayor primero.
            boolean tomarIzq = ascendente ? izquierda[i] <= derecha[j] : izquierda[i] >= derecha[j]; // Decide de qué lado tomar
            if (tomarIzq) { // Si toca tomar de la izquierda
                arr[k] = izquierda[i]; // Coloca el de la izquierda
                i++; // Avanza en la izquierda
            } else { // Si toca tomar de la derecha
                arr[k] = derecha[j]; // Coloca el de la derecha
                j++; // Avanza en la derecha
            }
            k++; // Avanza en el arreglo original
        }

        // Copiar los elementos que hayan sobrado
        while (i < n1) { // Si sobraron en la izquierda
            arr[k] = izquierda[i]; // Los copia
            i++; // Avanza en la izquierda
            k++; // Avanza en el original
        }
        while (j < n2) { // Si sobraron en la derecha
            arr[k] = derecha[j]; // Los copia
            j++; // Avanza en la derecha
            k++; // Avanza en el original
        }
    }

    // ===================== Versión genérica (objetos) =====================

    /**
     * Ordena un arreglo de objetos (Medicamento, Paciente, etc.) según el criterio dado.
     * Ejemplo: MergeSort.ordenar(meds, MergeSort.MED_POR_NOMBRE, true);
     */
    public static <T> void ordenar(T[] arr, Criterio<T> criterio, boolean ascendente) { // Punto de entrada para objetos
        if (arr == null || arr.length < 2) return; // Nada que ordenar si es nulo o tiene 0-1 elementos
        mergeSort(arr, 0, arr.length - 1, criterio, ascendente); // Ordena todo el arreglo
    }

    private static <T> void mergeSort(T[] arr, int izq, int der, Criterio<T> criterio, boolean ascendente) { // Divide recursivamente
        if (izq < der) { // Si el rango tiene más de un elemento
            int medio = izq + (der - izq) / 2; // Punto medio
            mergeSort(arr, izq, medio, criterio, ascendente); // Ordena la mitad izquierda
            mergeSort(arr, medio + 1, der, criterio, ascendente); // Ordena la mitad derecha
            mezclar(arr, izq, medio, der, criterio, ascendente); // Une ambas mitades
        }
    }

    @SuppressWarnings("unchecked") // Silencia advertencias de los casts (T)
    private static <T> void mezclar(T[] arr, int izq, int medio, int der, Criterio<T> criterio, boolean ascendente) { // Mezcla dos mitades ordenadas
        int n1 = medio - izq + 1; // Tamaño de la mitad izquierda
        int n2 = der - medio; // Tamaño de la mitad derecha

        Object[] izquierda = new Object[n1]; // Temporal izquierdo (Object porque no se puede crear T[])
        Object[] derecha = new Object[n2]; // Temporal derecho

        for (int i = 0; i < n1; i++) { // Recorre la mitad izquierda
            izquierda[i] = arr[izq + i]; // Copia al temporal izquierdo
        }
        for (int j = 0; j < n2; j++) { // Recorre la mitad derecha
            derecha[j] = arr[medio + 1 + j]; // Copia al temporal derecho
        }

        int i = 0, j = 0, k = izq; // Índices: i izquierda, j derecha, k arreglo original

        while (i < n1 && j < n2) { // Mientras queden elementos en ambas mitades
            int cmp = criterio.comparar((T) izquierda[i], (T) derecha[j]); // Compara con el criterio dado
            boolean tomarIzq = ascendente ? cmp <= 0 : cmp >= 0; // Decide de qué lado tomar (<= mantiene estabilidad)
            if (tomarIzq) { // Si toca tomar de la izquierda
                arr[k] = (T) izquierda[i]; // Coloca el de la izquierda
                i++; // Avanza en la izquierda
            } else { // Si toca tomar de la derecha
                arr[k] = (T) derecha[j]; // Coloca el de la derecha
                j++; // Avanza en la derecha
            }
            k++; // Avanza en el arreglo original
        }

        while (i < n1) { // Si sobraron en la izquierda
            arr[k] = (T) izquierda[i]; // Los copia
            i++; // Avanza en la izquierda
            k++; // Avanza en el original
        }
        while (j < n2) { // Si sobraron en la derecha
            arr[k] = (T) derecha[j]; // Los copia
            j++; // Avanza en la derecha
            k++; // Avanza en el original
        }
    }

    // ===================== Criterios para el sistema =====================

    public static final Criterio<Medicamento> MED_POR_ID = new Criterio<Medicamento>() { // Criterio: ordenar por id
        @Override // Implementa el método de la interfaz
        public int comparar(Medicamento a, Medicamento b) { // Compara dos medicamentos
            return Integer.compare(a.getId(), b.getId()); // Compara sus ids
        }
    };

    public static final Criterio<Medicamento> MED_POR_NOMBRE = new Criterio<Medicamento>() { // Criterio: ordenar por nombre
        @Override // Implementa el método de la interfaz
        public int comparar(Medicamento a, Medicamento b) { // Compara dos medicamentos
            return normalizar(a.getNombre()).compareTo(normalizar(b.getNombre())); // Compara nombres sin acentos ni mayúsculas
        }
    };

    public static final Criterio<Medicamento> MED_POR_CANTIDAD = new Criterio<Medicamento>() { // Criterio: ordenar por existencia
        @Override // Implementa el método de la interfaz
        public int comparar(Medicamento a, Medicamento b) { // Compara dos medicamentos
            return Integer.compare(a.getCantidad(), b.getCantidad()); // Compara sus cantidades
        }
    };

    /** La caducidad se guarda como AAAA-MM-DD, así que comparar el texto ordena por fecha. */
    public static final Criterio<Medicamento> MED_POR_CADUCIDAD = new Criterio<Medicamento>() { // Criterio: ordenar por caducidad
        @Override // Implementa el método de la interfaz
        public int comparar(Medicamento a, Medicamento b) { // Compara dos medicamentos
            return texto(a.getCaducidad()).compareTo(texto(b.getCaducidad())); // Compara las fechas como texto
        }
    };

    /** Regresa el criterio que corresponde al parámetro "orden" de la vista. */
    public static Criterio<Medicamento> criterioMedicamento(String campo) { // Elige el criterio según el campo
        if ("nombre".equals(campo)) return MED_POR_NOMBRE; // "nombre" -> por nombre
        if ("cantidad".equals(campo)) return MED_POR_CANTIDAD; // "cantidad" -> por existencia
        if ("caducidad".equals(campo)) return MED_POR_CADUCIDAD; // "caducidad" -> por fecha
        return MED_POR_ID; // Por defecto -> por id
    }

    private static String texto(String s) { // Evita nulos y espacios sobrantes
        return s == null ? "" : s.trim(); // Nulo se vuelve "", si no se recorta
    }

    /**
     * Prepara un nombre para compararlo: minúsculas y sin acentos, para que
     * "Ácido" quede junto a la "a" y no al final. Se usa también en la búsqueda
     * binaria, porque ambas deben comparar exactamente igual.
     */
    public static String normalizar(String s) { // Pasa a minúsculas y quita acentos
        if (s == null) return ""; // Nulo se vuelve cadena vacía
        String minus = s.trim().toLowerCase(); // Recorta espacios y pasa a minúsculas
        StringBuilder sb = new StringBuilder(minus.length()); // Constructor del texto resultante
        for (int i = 0; i < minus.length(); i++) { // Recorre cada carácter
            char c = minus.charAt(i); // Carácter actual
            switch (c) { // Revisa si es una vocal acentuada
                case 'á': c = 'a'; break; // á -> a
                case 'é': c = 'e'; break; // é -> e
                case 'í': c = 'i'; break; // í -> i
                case 'ó': c = 'o'; break; // ó -> o
                case 'ú': case 'ü': c = 'u'; break; // ú, ü -> u
                default: break; // Otros caracteres se quedan igual
            }
            sb.append(c); // Agrega el carácter (ya sin acento)
        }
        return sb.toString(); // Devuelve el texto normalizado
    }
}
