package pe.loayza.cronograma.modelo.verificacion;

public enum Veredicto {
    OK, DUDA, FALLA;

    /** El peor de los dos: si una hija duda, el conjunto duda. */
    public Veredicto peor(Veredicto otro) {
        return this.ordinal() >= otro.ordinal() ? this : otro;
    }
}
