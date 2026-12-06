package mx.edu.utez.int_nelida.Adicionales; // Paquete de estructuras de datos auxiliares

public class Pila<T> { // Pila genérica LIFO (último en entrar, primero en salir)
    private Nodo<T> cima; // Nodo en la parte superior de la pila
    private int tamanio; // Cantidad de elementos en la pila

    public Pila() { // Constructor: inicia la pila vacía
        cima = null; // Sin cima
        tamanio = 0; // Cero elementos
    }

    public void push(T dato) { // Apila un dato en la cima
        Nodo<T> nuevaCima = new Nodo<>(dato); // Crea el nodo con el dato
        nuevaCima.siguiente = cima; // El nuevo apunta a la cima anterior
        cima = nuevaCima; // El nuevo se vuelve la cima
        tamanio++; // Aumenta el contador
    }

    public T pop() { // Saca y devuelve el elemento de la cima
        if (isEmpty()) { // Valida que haya elementos
            throw new IllegalStateException("La pila está vacía, no tiene datos."); // Error si está vacía
        }
        T cimaValor = cima.valor; // Guarda el valor de la cima
        cima = cima.siguiente; // La cima baja al siguiente nodo
        tamanio--; // Disminuye el contador
        return cimaValor; // Devuelve el valor sacado
    }

    public T peek() { // Devuelve la cima sin sacarla
        if (isEmpty()) { // Valida que haya elementos
            throw new IllegalStateException("La pila está vacía, no tiene datos."); // Error si está vacía
        }
        return cima.valor; // Regresa el valor de la cima
    }

    public void vaciar() { // Elimina todos los elementos
        cima = null; // Suelta la referencia a la cima
        tamanio = 0; // Reinicia el contador
    }

    @SuppressWarnings("unchecked") // Silencia la advertencia del cast genérico
    public T[] aArreglo(T[] destino) { // Copia la pila a un arreglo (de cima a fondo)
        if (destino.length < tamanio) { // Si el arreglo recibido es muy pequeño
            destino = (T[]) java.lang.reflect.Array.newInstance( // Crea uno nuevo del mismo tipo
                    destino.getClass().getComponentType(), tamanio); // con el tamaño exacto de la pila
        }
        Nodo<T> actual = cima; // Empieza desde la cima
        int i = 0; // Índice de escritura en el arreglo
        while (actual != null) { // Recorre todos los nodos
            destino[i++] = actual.valor; // Copia el valor y avanza el índice
            actual = actual.siguiente; // Baja al siguiente nodo
        }
        return destino; // Devuelve el arreglo lleno
    }

    /**
     * Devuelve los elementos de abajo hacia arriba (orden cronológico de push).
     */
    @SuppressWarnings("unchecked") // Silencia la advertencia del cast genérico
    public T[] aArregloCronologico(T[] destino) { // Copia la pila en orden de inserción
        T[] invertido = aArreglo(destino); // Obtiene los elementos de cima a fondo
        T[] cronologico = (T[]) java.lang.reflect.Array.newInstance( // Crea un arreglo nuevo del mismo tipo
                destino.getClass().getComponentType(), tamanio); // con el tamaño de la pila
        for (int i = 0; i < tamanio; i++) { // Recorre cada posición
            cronologico[i] = invertido[tamanio - 1 - i]; // Copia en orden inverso (fondo primero)
        }
        return cronologico; // Devuelve el arreglo en orden cronológico
    }

    public int tamanio() { // Devuelve cuántos elementos hay
        return tamanio; // Regresa el contador
    }

    public boolean isEmpty() { // Indica si la pila no tiene elementos
        return cima == null; // Vacía si no hay cima
    }
}
