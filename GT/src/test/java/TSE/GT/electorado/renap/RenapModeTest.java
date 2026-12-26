package TSE.GT.electorado.renap;

import TSE.GT.electorado.infrastructure.renap.RenapCitizenRegistryAdapter;
import TSE.GT.electorado.infrastructure.renap.StubRenapAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.annotation.AnnotatedBeanDefinitionReader;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class RenapModeTest {
    @Test
    void productionAlwaysUsesTheRealRegistry() {
        // RENAP_MODE=stub, copiado de .env.example, llega como renap.mode y no debe influir en prod.
        MockEnvironment prod = new MockEnvironment().withProperty("renap.mode", "stub");
        prod.setActiveProfiles("prod");
        assertThat(registered(prod)).containsExactly(RenapCitizenRegistryAdapter.class.getName());
    }

    @Test
    void demoChoosesTheRegistryWithItsOwnProperty() {
        for (String mode : new String[]{"stub", "real"}) {
            MockEnvironment demo = new MockEnvironment().withProperty("demo.renap.mode", mode);
            demo.setActiveProfiles("demo");
            assertThat(registered(demo)).containsExactly(mode.equals("stub")
                    ? StubRenapAdapter.class.getName() : RenapCitizenRegistryAdapter.class.getName());
        }
    }

    private static String[] registered(MockEnvironment environment) {
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        AnnotatedBeanDefinitionReader reader = new AnnotatedBeanDefinitionReader(beans, environment);
        reader.register(RenapCitizenRegistryAdapter.class, StubRenapAdapter.class);
        return java.util.Arrays.stream(beans.getBeanDefinitionNames())
                .map(name -> beans.getBeanDefinition(name).getBeanClassName())
                .filter(type -> type.startsWith("TSE.")).toArray(String[]::new);
    }
}
