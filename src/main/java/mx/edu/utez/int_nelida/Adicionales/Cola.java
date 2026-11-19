package mx.edu.utez.int_nelida.Adicionales;

import java.util.NoSuchElementException;

public class Cola<T> {
    private Nodo<T> primero;
    private Nodo<T> ultimo;
    private int tamanio;

    public Cola() {
        primero = null;
        ultimo = null;
        tamanio = 0;
    }

    public void agregar(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        if (ultimo != null) {
            ultimo.siguiente = nuevo;
        }
        ultimo = nuevo;
        if (primero == null) {
            primero = ultimo;
        }
        tamanio++;
    }

    public T atender() {
        if (estaVacia()) {
            throw new NoSuchElementException("La cola está vacía");
        }
        T primerValor = primero.valor;
        primero = primero.siguiente;
        if (primero == null) {
            ultimo = null;
        }
        tamanio--;
        return primerValor;
    }

    public T consultarPrimero() {
        if (estaVacia()) {
            throw new NoSuchElementException("La cola está vacía");
        }
        return primero.valor;
    }

    public void mostrar() {
        Nodo<T> actual = primero;
        while (actual != null) {
            System.out.println(actual.valor);
            System.out.println("---------------------------------------------");
            actual = actual.siguiente;
        }
    }

    @SuppressWarnings("unchecked")
    public T[] aArreglo(T[] destino) {
        if (destino.length < tamanio) {
            destino = (T[]) java.lang.reflect.Array.newInstance(
                    destino.getClass().getComponentType(), tamanio);
        }
        Nodo<T> actual = primero;
        int i = 0;
        while (actual != null) {
            destino[i++] = actual.valor;
            actual = actual.siguiente;
        }
        return destino;
    }

    public int tamanio() {
        return tamanio;
    }

    public boolean estaVacia() {
        return primero == null;
    }
}
