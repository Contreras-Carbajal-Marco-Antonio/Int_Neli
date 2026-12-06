package mx.edu.utez.int_nelida.Adicionales; // Paquete de estructuras de datos auxiliares

/**
 * Lista enlazada simple (sin ArrayList) para catálogos y colecciones con CRUD.
 */
public class Lista<T> { // Lista enlazada genérica
    private Nodo<T> primero; // Primer nodo de la lista
    private int tamanio; // Cantidad de elementos

    public Lista() { // Constructor: inicia la lista vacía
        primero = null; // Sin primer nodo
        tamanio = 0; // Cero elementos
    }

    public void agregar(T dato) { // Agrega un dato al final de la lista
        Nodo<T> nuevo = new Nodo<>(dato); // Crea el nodo con el dato
        if (primero == null) { // Si la lista está vacía
            primero = nuevo; // El nuevo es el primero
        } else { // Si ya hay elementos
            Nodo<T> actual = primero; // Empieza desde el inicio
            while (actual.siguiente != null) { // Avanza hasta el último nodo
                actual = actual.siguiente; // Pasa al siguiente
            }
            actual.siguiente = nuevo; // Enlaza el nuevo al final
        }
        tamanio++; // Aumenta el contador
    }

    public T obtener(int indice) { // Devuelve el elemento en la posición indicada
        if (indice < 0 || indice >= tamanio) { // Valida que el índice exista
            throw new IndexOutOfBoundsException("Índice fuera de rango"); // Error si está fuera de rango
        }
        Nodo<T> actual = primero; // Empieza desde el inicio
        for (int i = 0; i < indice; i++) { // Avanza 'indice' veces
            actual = actual.siguiente; // Pasa al siguiente nodo
        }
        return actual.valor; // Devuelve el valor encontrado
    }

    public boolean eliminarEn(int indice) { // Elimina el elemento en la posición indicada
        if (indice < 0 || indice >= tamanio || primero == null) { // Valida índice y lista no vacía
            return false; // No se pudo eliminar
        }
        if (indice == 0) { // Si se elimina el primero
            primero = primero.siguiente; // El segundo pasa a ser el primero
            tamanio--; // Disminuye el contador
            return true; // Eliminación exitosa
        }
        Nodo<T> actual = primero; // Empieza desde el inicio
        for (int i = 0; i < indice - 1; i++) { // Avanza hasta el nodo anterior al que se elimina
            actual = actual.siguiente; // Pasa al siguiente nodo
        }
        actual.siguiente = actual.siguiente.siguiente; // Salta el nodo eliminado
        tamanio--; // Disminuye el contador
        return true; // Eliminación exitosa
    }

    public boolean reemplazar(int indice, T nuevoValor) { // Cambia el valor en una posición
        if (indice < 0 || indice >= tamanio) { // Valida que el índice exista
            return false; // No se pudo reemplazar
        }
        Nodo<T> actual = primero; // Empieza desde el inicio
        for (int i = 0; i < indice; i++) { // Avanza hasta la posición
            actual = actual.siguiente; // Pasa al siguiente nodo
        }
        actual.valor = nuevoValor; // Sustituye el valor
        return true; // Reemplazo exitoso
    }

    public int tamanio() { // Devuelve cuántos elementos hay
        return tamanio; // Regresa el contador
    }

    public boolean estaVacia() { // Indica si la lista no tiene elementos
        return tamanio == 0; // Vacía si el contador es cero
    }

    public void vaciar() { // Elimina todos los elementos
        primero = null; // Suelta la referencia al primer nodo
        tamanio = 0; // Reinicia el contador
    }

    @SuppressWarnings("unchecked") // Silencia la advertencia del cast genérico
    public T[] aArreglo(T[] destino) { // Copia la lista a un arreglo
        if (destino.length < tamanio) { // Si el arreglo recibido es muy pequeño
            destino = (T[]) java.lang.reflect.Array.newInstance( // Crea uno nuevo del mismo tipo
                    destino.getClass().getComponentType(), tamanio); // con el tamaño exacto de la lista
        }
        Nodo<T> actual = primero; // Empieza desde el inicio
        int i = 0; // Índice de escritura en el arreglo
        while (actual != null) { // Recorre todos los nodos
            destino[i++] = actual.valor; // Copia el valor y avanza el índice
            actual = actual.siguiente; // Pasa al siguiente nodo
        }
        return destino; // Devuelve el arreglo lleno
    }

    public Lista<T> copiar() { // Crea una copia independiente de la lista
        Lista<T> copia = new Lista<>(); // Nueva lista vacía
        Nodo<T> actual = primero; // Empieza desde el inicio
        while (actual != null) { // Recorre todos los nodos
            copia.agregar(actual.valor); // Agrega cada valor a la copia
            actual = actual.siguiente; // Pasa al siguiente nodo
        }
        return copia; // Devuelve la copia
    }
}
