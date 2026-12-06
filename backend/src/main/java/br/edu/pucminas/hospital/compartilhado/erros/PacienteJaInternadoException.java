package br.edu.pucminas.hospital.compartilhado.erros;

public class PacienteJaInternadoException extends RegraNegocioException {
    public PacienteJaInternadoException() { super("Paciente ja possui uma internacao ativa."); }
}
