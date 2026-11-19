package mx.edu.utez.int_nelida.Adicionales;

public class Pila<T> {
    private Nodo<T> cima;
    private int tamanio;

    public Pila() {
        cima = null;
        tamanio = 0;
    }

    public void push(T dato) {
        Nodo<T> nuevaCima = new Nodo<>(dato);
        nuevaCima.siguiente = cima;
        cima = nuevaCima;
        tamanio++;
    }

    public T pop() {
        if (isEmpty()) {
            throw new IllegalStateException("La pila está vacía, no tiene datos.");
        }
        T cimaValor = cima.valor;
        cima = cima.siguiente;
        tamanio--;
        return cimaValor;
    }

    public T peek() {
        if (isEmpty()) {
            throw new IllegalStateException("La pila está vacía, no tiene datos.");
        }
        return cima.valor;
    }

    public void vaciar() {
        cima = null;
        tamanio = 0;
    }

    @SuppressWarnings("unchecked")
    public T[] aArreglo(T[] destino) {
        if (destino.length < tamanio) {
            destino = (T[]) java.lang.reflect.Array.newInstance(
                    destino.getClass().getComponentType(), tamanio);
        }
        Nodo<T> actual = cima;
        int i = 0;
        while (actual != null) {
            destino[i++] = actual.valor;
            actual = actual.siguiente;
        }
        return destino;
    }

    /**
     * Devuelve los elementos de abajo hacia arriba (orden cronológico de push).
     */
    @SuppressWarnings("unchecked")
    public T[] aArregloCronologico(T[] destino) {
        T[] invertido = aArreglo(destino);
        T[] cronologico = (T[]) java.lang.reflect.Array.newInstance(
                destino.getClass().getComponentType(), tamanio);
        for (int i = 0; i < tamanio; i++) {
            cronologico[i] = invertido[tamanio - 1 - i];
        }
        return cronologico;
    }

    public int tamanio() {
        return tamanio;
    }

    public boolean isEmpty() {
        return cima == null;
    }
}
