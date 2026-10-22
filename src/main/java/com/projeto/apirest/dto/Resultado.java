package com.projeto.apirest.dto;

// Resposta dos services para os controllers: ou traz os dados, ou traz o erro e o status HTTP.
// Assim as regras de negócio são tratadas com if/else, sem lançar exceções.
public class Resultado<T> {

    public static final int OK = 200;
    public static final int CRIADO = 201;
    public static final int SEM_CONTEUDO = 204;
    public static final int DADOS_INVALIDOS = 400;
    public static final int NAO_ENCONTRADO = 404;
    public static final int CONFLITO = 409;

    private final int status;
    private final T dados;
    private final String erro;

    private Resultado(int status, T dados, String erro) {
        this.status = status;
        this.dados = dados;
        this.erro = erro;
    }

    public static <T> Resultado<T> ok(T dados) {
        return new Resultado<>(OK, dados, null);
    }

    public static <T> Resultado<T> criado(T dados) {
        return new Resultado<>(CRIADO, dados, null);
    }

    public static <T> Resultado<T> semConteudo() {
        return new Resultado<>(SEM_CONTEUDO, null, null);
    }

    public static <T> Resultado<T> erro(int status, String mensagem) {
        return new Resultado<>(status, null, mensagem);
    }

    public boolean temErro() {
        return erro != null;
    }

    public int getStatus() {
        return status;
    }

    public T getDados() {
        return dados;
    }

    public String getErro() {
        return erro;
    }
}
