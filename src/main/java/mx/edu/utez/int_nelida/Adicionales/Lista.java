package mx.edu.utez.int_nelida.Adicionales;

/**
 * Lista enlazada simple (sin ArrayList) para catálogos y colecciones con CRUD.
 */
public class Lista<T> {
    private Nodo<T> primero;
    private int tamanio;

    public Lista() {
        primero = null;
        tamanio = 0;
    }

    public void agregar(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        if (primero == null) {
            primero = nuevo;
        } else {
            Nodo<T> actual = primero;
            while (actual.siguiente != null) {
                actual = actual.siguiente;
            }
            actual.siguiente = nuevo;
        }
        tamanio++;
    }

    public T obtener(int indice) {
        if (indice < 0 || indice >= tamanio) {
            throw new IndexOutOfBoundsException("Índice fuera de rango");
        }
        Nodo<T> actual = primero;
        for (int i = 0; i < indice; i++) {
            actual = actual.siguiente;
        }
        return actual.valor;
    }

    public boolean eliminarEn(int indice) {
        if (indice < 0 || indice >= tamanio || primero == null) {
            return false;
        }
        if (indice == 0) {
            primero = primero.siguiente;
            tamanio--;
            return true;
        }
        Nodo<T> actual = primero;
        for (int i = 0; i < indice - 1; i++) {
            actual = actual.siguiente;
        }
        actual.siguiente = actual.siguiente.siguiente;
        tamanio--;
        return true;
    }

    public boolean reemplazar(int indice, T nuevoValor) {
        if (indice < 0 || indice >= tamanio) {
            return false;
        }
        Nodo<T> actual = primero;
        for (int i = 0; i < indice; i++) {
            actual = actual.siguiente;
        }
        actual.valor = nuevoValor;
        return true;
    }

    public int tamanio() {
        return tamanio;
    }

    public boolean estaVacia() {
        return tamanio == 0;
    }

    public void vaciar() {
        primero = null;
        tamanio = 0;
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

    public Lista<T> copiar() {
        Lista<T> copia = new Lista<>();
        Nodo<T> actual = primero;
        while (actual != null) {
            copia.agregar(actual.valor);
            actual = actual.siguiente;
        }
        return copia;
    }
}
