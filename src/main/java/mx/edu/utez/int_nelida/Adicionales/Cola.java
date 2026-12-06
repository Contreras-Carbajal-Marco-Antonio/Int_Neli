package mx.edu.utez.int_nelida.Adicionales; // Paquete de estructuras de datos auxiliares

import java.util.NoSuchElementException; // Excepción para cuando se pide un elemento que no existe

public class Cola<T> { // Cola genérica FIFO (primero en entrar, primero en salir)
    private Nodo<T> primero; // Nodo al frente de la cola (el próximo en salir)
    private Nodo<T> ultimo; // Nodo al final de la cola (el último en llegar)
    private int tamanio; // Cantidad de elementos en la cola

    public Cola() { // Constructor: inicia la cola vacía
        primero = null; // Sin frente
        ultimo = null; // Sin final
        tamanio = 0; // Cero elementos
    }

    public void agregar(T dato) { // Encola un dato al final
        Nodo<T> nuevo = new Nodo<>(dato); // Crea el nodo con el dato
        if (ultimo != null) { // Si ya hay elementos en la cola
            ultimo.siguiente = nuevo; // El último actual apunta al nuevo
        }
        ultimo = nuevo; // El nuevo pasa a ser el último
        if (primero == null) { // Si la cola estaba vacía
            primero = ultimo; // El nuevo también es el primero
        }
        tamanio++; // Aumenta el contador
    }

    public T atender() { // Saca y devuelve el elemento del frente
        if (estaVacia()) { // Valida que haya elementos
            throw new NoSuchElementException("La cola está vacía"); // Error si no hay nada que atender
        }
        T primerValor = primero.valor; // Guarda el valor del frente
        primero = primero.siguiente; // Avanza el frente al siguiente nodo
        if (primero == null) { // Si la cola quedó vacía
            ultimo = null; // También se limpia el final
        }
        tamanio--; // Disminuye el contador
        return primerValor; // Devuelve el valor atendido
    }

    public T consultarPrimero() { // Devuelve el frente sin sacarlo
        if (estaVacia()) { // Valida que haya elementos
            throw new NoSuchElementException("La cola está vacía"); // Error si está vacía
        }
        return primero.valor; // Regresa el valor del frente
    }

    public void mostrar() { // Imprime en consola todos los elementos
        Nodo<T> actual = primero; // Empieza desde el frente
        while (actual != null) { // Recorre hasta el final
            System.out.println(actual.valor); // Imprime el valor actual
            System.out.println("---------------------------------------------"); // Imprime un separador
            actual = actual.siguiente; // Avanza al siguiente nodo
        }
    }

    @SuppressWarnings("unchecked") // Silencia la advertencia del cast genérico
    public T[] aArreglo(T[] destino) { // Copia la cola a un arreglo (de frente a final)
        if (destino.length < tamanio) { // Si el arreglo recibido es muy pequeño
            destino = (T[]) java.lang.reflect.Array.newInstance( // Crea uno nuevo del mismo tipo
                    destino.getClass().getComponentType(), tamanio); // con el tamaño exacto de la cola
        }
        Nodo<T> actual = primero; // Empieza desde el frente
        int i = 0; // Índice de escritura en el arreglo
        while (actual != null) { // Recorre todos los nodos
            destino[i++] = actual.valor; // Copia el valor y avanza el índice
            actual = actual.siguiente; // Avanza al siguiente nodo
        }
        return destino; // Devuelve el arreglo lleno
    }

    public int tamanio() { // Devuelve cuántos elementos hay
        return tamanio; // Regresa el contador
    }

    public boolean estaVacia() { // Indica si la cola no tiene elementos
        return primero == null; // Vacía si no hay frente
    }
}
