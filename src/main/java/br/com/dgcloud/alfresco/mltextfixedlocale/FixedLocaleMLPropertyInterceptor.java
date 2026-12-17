package br.com.dgcloud.alfresco.mltextfixedlocale;

import java.util.Locale;

import org.alfresco.repo.node.MLPropertyInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.extensions.surf.util.I18NUtil;
import org.springframework.util.StringUtils;

/**
 * Locks the Alfresco {@link MLPropertyInterceptor} to a fixed locale, so that
 * {@code d:mltext} properties are always read from and written to the same
 * locale entry, regardless of the caller's content locale.
 * <p>
 * The interceptor is also forced to be non ML-aware while running, so callers
 * (Share, REST, scripts) always see a single plain value instead of the whole
 * {@code MLText}.
 * <p>
 * No dependency on project specific code: this class is meant to be moved
 * as-is into a standalone add-on.
 */
public class FixedLocaleMLPropertyInterceptor extends MLPropertyInterceptor implements InitializingBean {

	private static final Log LOG = LogFactory.getLog(FixedLocaleMLPropertyInterceptor.class);

	private boolean enabled = true;
	private String fixedLocale;
	private Locale locale;

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public void setFixedLocale(String fixedLocale) {
		this.fixedLocale = fixedLocale;
	}

	@Override
	public void afterPropertiesSet() {
		if (!enabled) {
			LOG.info("Fixed-locale ML property interceptor is disabled; using stock behaviour");
			return;
		}
		if (fixedLocale == null || fixedLocale.trim().isEmpty()) {
			throw new IllegalStateException("mltext.fixedLocale.value must be set when mltext.fixedLocale.enabled=true");
		}
		Locale parsed = StringUtils.parseLocale(fixedLocale.trim());
		if (parsed == null || parsed.getLanguage().isEmpty()) {
			throw new IllegalStateException("Invalid mltext.fixedLocale.value: '" + fixedLocale + "'");
		}
		this.locale = parsed;
		LOG.info("ML property interceptor locked to locale " + parsed);
	}

	@Override
	public Object invoke(MethodInvocation invocation) throws Throwable {
		if (!enabled || locale == null) {
			return super.invoke(invocation);
		}
		Locale previousLocale = I18NUtil.getContentLocale();
		boolean previousAware = MLPropertyInterceptor.setMLAware(false);
		I18NUtil.setContentLocale(locale);
		try {
			return super.invoke(invocation);
		} finally {
			I18NUtil.setContentLocale(previousLocale);
			MLPropertyInterceptor.setMLAware(previousAware);
		}
	}
}
