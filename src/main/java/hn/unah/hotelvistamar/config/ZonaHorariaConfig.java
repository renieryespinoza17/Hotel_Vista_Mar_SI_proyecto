package hn.unah.hotelvistamar.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Configuration;

/**
 * Honduras usa UTC-6 todo el año. Muchos contenedores MySQL corren en UTC, y entonces NOW(), CURDATE()
 * y los DEFAULT CURRENT_TIMESTAMP quedarían 6 horas adelantados. Cada conexión fija la hora de Honduras.
 */
@Configuration
public class ZonaHorariaConfig implements BeanPostProcessor {

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        if (bean instanceof HikariDataSource ds && ds.getConnectionInitSql() == null) {
            ds.setConnectionInitSql("SET time_zone = '-06:00'");
        }
        return bean;
    }
}
