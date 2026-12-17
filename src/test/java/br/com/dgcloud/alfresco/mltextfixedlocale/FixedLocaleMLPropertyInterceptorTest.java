package br.com.dgcloud.alfresco.mltextfixedlocale;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Locale;

import org.alfresco.repo.node.MLPropertyInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.extensions.surf.util.I18NUtil;

class FixedLocaleMLPropertyInterceptorTest {

	@AfterEach
	void cleanup() {
		I18NUtil.setContentLocale(null);
		MLPropertyInterceptor.setMLAware(false);
	}

	private FixedLocaleMLPropertyInterceptor build(boolean enabled, String value) {
		FixedLocaleMLPropertyInterceptor i = new FixedLocaleMLPropertyInterceptor();
		i.setEnabled(enabled);
		i.setFixedLocale(value);
		i.afterPropertiesSet();
		return i;
	}

	/** Invocation on an unknown method: super.invoke just proceeds, letting us observe thread state. */
	private MethodInvocation probe(Locale[] seenLocale, boolean[] seenAware) throws Throwable {
		MethodInvocation inv = Mockito.mock(MethodInvocation.class);
		Mockito.when(inv.getMethod()).thenReturn(Object.class.getMethod("toString"));
		Mockito.when(inv.getArguments()).thenReturn(new Object[0]);
		Mockito.when(inv.proceed()).thenAnswer(a -> {
			seenLocale[0] = I18NUtil.getContentLocale();
			seenAware[0] = MLPropertyInterceptor.isMLAware();
			return "ok";
		});
		return inv;
	}

	@Test
	void usesFixedLocaleAndNonAwareThenRestores() throws Throwable {
		I18NUtil.setContentLocale(Locale.ENGLISH);
		MLPropertyInterceptor.setMLAware(true);
		Locale[] l = new Locale[1];
		boolean[] a = new boolean[] { true };
		assertEquals("ok", build(true, "pt_BR").invoke(probe(l, a)));
		assertEquals(new Locale("pt", "BR"), l[0]);
		assertFalse(a[0]);
		assertEquals(Locale.ENGLISH, I18NUtil.getContentLocale());
		assertTrue(MLPropertyInterceptor.isMLAware());
	}

	@Test
	void restoresOnException() throws Throwable {
		I18NUtil.setContentLocale(Locale.FRENCH);
		MethodInvocation inv = Mockito.mock(MethodInvocation.class);
		Mockito.when(inv.getMethod()).thenReturn(Object.class.getMethod("toString"));
		Mockito.when(inv.getArguments()).thenReturn(new Object[0]);
		Mockito.when(inv.proceed()).thenThrow(new IllegalStateException("x"));
		assertThrows(IllegalStateException.class, () -> build(true, "pt_BR").invoke(inv));
		assertEquals(Locale.FRENCH, I18NUtil.getContentLocale());
	}

	@Test
	void disabledKeepsStockBehaviour() throws Throwable {
		I18NUtil.setContentLocale(Locale.ENGLISH);
		Locale[] l = new Locale[1];
		build(false, null).invoke(probe(l, new boolean[1]));
		assertEquals(Locale.ENGLISH, l[0]);
	}

	@Test
	void invalidOrMissingLocaleFailsAtStartup() {
		assertThrows(IllegalStateException.class, () -> build(true, ""));
		assertThrows(IllegalStateException.class, () -> build(true, null));
	}
}
