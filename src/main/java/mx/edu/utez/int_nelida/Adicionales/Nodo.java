package mx.edu.utez.int_nelida.Adicionales;

public class Nodo<T> {
    T valor;
    Nodo<T> siguiente;

    public Nodo(T valor) {
        this.valor = valor;
        siguiente = null;
    }
}
