package org.fibb.adapters.config;

import org.fibb.domain.ddd.DomaineService;
import org.springframework.aop.support.DefaultBeanFactoryPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.transaction.interceptor.MatchAlwaysTransactionAttributeSource;
import org.springframework.transaction.interceptor.RollbackRuleAttribute;
import org.springframework.transaction.interceptor.RuleBasedTransactionAttribute;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import java.time.Clock;
import java.util.List;

/** Chaque appel à un service du domaine est une transaction, sans annotation Spring dans le domaine. */
@Configuration(proxyBeanMethods = false)
public class TransactionsDomaineConfig {

    private static final String INTERCEPTEUR = "intercepteurTransactionsDomaine";

    @Bean(INTERCEPTEUR)
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static TransactionInterceptor intercepteurTransactionsDomaine() {
        RuleBasedTransactionAttribute attribut = new RuleBasedTransactionAttribute();
        attribut.setRollbackRules(List.of(new RollbackRuleAttribute(RuntimeException.class)));
        MatchAlwaysTransactionAttributeSource source = new MatchAlwaysTransactionAttributeSource();
        source.setTransactionAttribute(attribut);
        TransactionInterceptor intercepteur = new TransactionInterceptor();
        intercepteur.setTransactionAttributeSource(source);
        return intercepteur;
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static DefaultBeanFactoryPointcutAdvisor transactionsDesServicesDuDomaine() {
        DefaultBeanFactoryPointcutAdvisor conseiller = new DefaultBeanFactoryPointcutAdvisor();
        conseiller.setPointcut(new AnnotationMatchingPointcut(DomaineService.class, true));
        conseiller.setAdviceBeanName(INTERCEPTEUR);
        return conseiller;
    }

    @Bean
    Clock horloge() {
        return Clock.systemDefaultZone();
    }
}
