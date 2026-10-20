/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package testesFW;

import com.super_bits.modulosSB.SBCore.ConfigGeral.ComoContextoExecCustomizavel;
import com.super_bits.modulosSB.SBCore.ConfigGeral.ConfiguradorCoreDeProjetoJarAbstrato;

import com.super_bits.modulosSB.SBCore.modulos.comunicacao.CentralComunicacaoDesktopTransient;

/**
 *
 * @author desenvolvedor
 */
public class ConfigCoreJunitPadraoDevAcoes extends ConfiguradorCoreDeProjetoJarAbstrato {

    @Override
    public void defineClassesBasicas(ComoContextoExecCustomizavel pConfiguracao) {
        super.defineClassesBasicas(pConfiguracao); //To change body of generated methods, choose Tools | Templates.
        pConfiguracao.setCentralComunicacao(CentralComunicacaoDesktopTransient.class);
        setIgnorarConfiguracaoAcoesDoSistema(true);

    }

    @Override
    public void defineFabricasDeACao(ComoContextoExecCustomizavel pConfig) {
        System.out.println("Nennuma Fabrica de ação foi definida neste projeto, para especificar as ações, extenda" + this.getClass().getSimpleName() + " e sobrescreva o metodo " + Thread.currentThread().getName());
    }

}
