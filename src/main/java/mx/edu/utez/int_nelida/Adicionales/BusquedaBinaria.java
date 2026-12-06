package mx.edu.utez.int_nelida.Adicionales; // Paquete de estructuras y algoritmos auxiliares

/**
 * Búsqueda binaria implementada a mano, sin Arrays.binarySearch() ni
 * Collections.binarySearch().
 *
 * REQUISITO: el arreglo debe estar ORDENADO por el mismo campo que se busca
 * (para eso se usa MergeSort antes de buscar).
 *
 * Complejidad: O(log n). En cada paso se descarta la mitad del arreglo.
 */
public class BusquedaBinaria { // Clase utilitaria con métodos de búsqueda binaria

    /**
     * Indica cómo se compara un elemento del arreglo contra lo que se busca.
     * Debe regresar:
     *   negativo -> el elemento va ANTES de lo buscado (buscar a la derecha)
     *   0        -> el elemento ES lo buscado
     *   positivo -> el elemento va DESPUÉS de lo buscado (buscar a la izquierda)
     */
    public interface Objetivo<T> { // Interfaz que define qué se está buscando
        int compararCon(T elemento); // Compara un elemento contra el objetivo
    }

    private BusquedaBinaria() {} // Constructor privado: no se crean instancias

    // ===================== Versión para int[] =====================

    /**
     * Busca un valor en un arreglo de enteros ordenado de forma ascendente.
     * @return la posición del valor, o -1 si no existe.
     */
    public static int buscar(int[] arr, int valor) { // Búsqueda binaria sobre enteros
        if (arr == null) return -1; // Arreglo nulo: no se encuentra nada
        int izq = 0; // Límite izquierdo del rango de búsqueda
        int der = arr.length - 1; // Límite derecho del rango de búsqueda

        while (izq <= der) { // Mientras el rango no esté vacío
            int medio = izq + (der - izq) / 2; // Posición central (evita desbordamiento)
            if (arr[medio] == valor) { // Si el central es el valor buscado
                return medio; // Devuelve su posición
            } else if (arr[medio] < valor) { // Si el central es menor
                izq = medio + 1;   // El valor está en la mitad derecha
            } else { // Si el central es mayor
                der = medio - 1;   // El valor está en la mitad izquierda
            }
        }
        return -1; // No se encontró el valor
    }

    // ===================== Versión genérica (objetos) =====================

    /**
     * Busca un objeto en un arreglo ordenado.
     * @return la posición del elemento encontrado, o -1 si no existe.
     */
    public static <T> int buscar(T[] arr, Objetivo<T> objetivo) { // Búsqueda binaria sobre objetos
        if (arr == null) return -1; // Arreglo nulo: no se encuentra nada
        int izq = 0; // Límite izquierdo del rango
        int der = arr.length - 1; // Límite derecho del rango

        while (izq <= der) { // Mientras el rango no esté vacío
            int medio = izq + (der - izq) / 2; // Posición central
            int cmp = objetivo.compararCon(arr[medio]); // Compara el central contra el objetivo
            if (cmp == 0) { // Si coincide
                return medio; // Devuelve su posición
            } else if (cmp < 0) { // Si el central va antes del objetivo
                izq = medio + 1; // Busca en la mitad derecha
            } else { // Si el central va después del objetivo
                der = medio - 1; // Busca en la mitad izquierda
            }
        }
        return -1; // No se encontró
    }

    /**
     * Igual que buscar(), pero si hay varios elementos que coinciden (por ejemplo,
     * todos los medicamentos que empiezan con "para") regresa la posición del PRIMERO.
     * Así después se pueden recorrer los demás hacia la derecha.
     * @return la posición de la primera coincidencia, o -1 si no hay ninguna.
     */
    public static <T> int buscarPrimero(T[] arr, Objetivo<T> objetivo) { // Encuentra la primera coincidencia
        if (arr == null) return -1; // Arreglo nulo: no se encuentra nada
        int izq = 0; // Límite izquierdo del rango
        int der = arr.length - 1; // Límite derecho del rango
        int encontrado = -1; // Última coincidencia hallada (aún ninguna)

        while (izq <= der) { // Mientras el rango no esté vacío
            int medio = izq + (der - izq) / 2; // Posición central
            int cmp = objetivo.compararCon(arr[medio]); // Compara el central contra el objetivo
            if (cmp == 0) { // Si coincide
                encontrado = medio;  // Lo guardamos y seguimos buscando a la izquierda
                der = medio - 1; // Reduce el rango a la mitad izquierda
            } else if (cmp < 0) { // Si el central va antes del objetivo
                izq = medio + 1; // Busca en la mitad derecha
            } else { // Si el central va después del objetivo
                der = medio - 1; // Busca en la mitad izquierda
            }
        }
        return encontrado; // Devuelve la primera coincidencia o -1
    }

    // ===================== Objetivos para el sistema =====================

    /** Busca un medicamento por ID (arreglo ordenado con MergeSort.MED_POR_ID). */
    public static Objetivo<Medicamento> medicamentoConId(final int id) { // Crea un objetivo para buscar por id
        return new Objetivo<Medicamento>() { // Clase anónima que implementa Objetivo
            @Override // Implementa el método de la interfaz
            public int compararCon(Medicamento m) { // Compara un medicamento contra el id buscado
                return Integer.compare(m.getId(), id); // Negativo, 0 o positivo según los ids
            }
        };
    }

    /** Busca un medicamento por nombre exacto, sin importar mayúsculas ni acentos (arreglo ordenado con MergeSort.MED_POR_NOMBRE). */
    public static Objetivo<Medicamento> medicamentoConNombre(String nombre) { // Crea un objetivo para buscar por nombre
        final String buscado = MergeSort.normalizar(nombre); // Nombre buscado en minúsculas y sin acentos
        return new Objetivo<Medicamento>() { // Clase anónima que implementa Objetivo
            @Override // Implementa el método de la interfaz
            public int compararCon(Medicamento m) { // Compara un medicamento contra el nombre buscado
                return MergeSort.normalizar(m.getNombre()).compareTo(buscado); // Comparación alfabética normalizada
            }
        };
    }

    /**
     * Busca medicamentos cuyo nombre EMPIEZA con el texto dado (arreglo ordenado con
     * MergeSort.MED_POR_NOMBRE). Funciona porque, al estar ordenados por nombre, todos
     * los que comparten prefijo quedan juntos.
     */
    public static Objetivo<Medicamento> medicamentoQueEmpiezaCon(String prefijo) { // Crea un objetivo para buscar por prefijo
        final String buscado = MergeSort.normalizar(prefijo); // Prefijo en minúsculas y sin acentos
        return new Objetivo<Medicamento>() { // Clase anónima que implementa Objetivo
            @Override // Implementa el método de la interfaz
            public int compararCon(Medicamento m) { // Compara el inicio del nombre contra el prefijo
                String actual = MergeSort.normalizar(m.getNombre()); // Nombre del medicamento normalizado
                if (actual.length() > buscado.length()) { // Si el nombre es más largo que el prefijo
                    actual = actual.substring(0, buscado.length()); // Lo recorta al largo del prefijo
                }
                return actual.compareTo(buscado); // Compara solo la parte inicial
            }
        };
    }
}
