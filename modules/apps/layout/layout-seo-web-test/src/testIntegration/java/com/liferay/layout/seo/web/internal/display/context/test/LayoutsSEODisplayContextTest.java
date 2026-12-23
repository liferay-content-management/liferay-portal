/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.frontend.taglib.servlet.taglib.ScreenNavigationEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Objects;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

/**
 * @author Mikel Lorza
 */
@RunWith(Arquillian.class)
public class LayoutsSEODisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetStructuredDataJSONObject() throws Exception {
		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			LayoutsSEODisplayContextTest.class);

		Group group = GroupTestUtil.addGroup();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				group.getGroupId(),
				_classNameLocalService.getClassNameId(AssetCategory.class),
				null);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		_testGetStructuredDataJSONObject(null, null, layout);

		LayoutSEOStructuredData layoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.createLayoutSEOStructuredData(
				0);

		layoutSEOStructuredData.setData(
			JSONUtil.put(
				"type", "Article"
			).toString());
		layoutSEOStructuredData.setEnabled(true);

		Layout draftLayout = layout.fetchDraftLayout();

		ServiceRegistration<LayoutSEOStructuredDataProvider>
			serviceRegistration = bundleContext.registerService(
				LayoutSEOStructuredDataProvider.class,
				new TestLayoutSEOStructuredDataProvider(
					layoutSEOStructuredData, draftLayout.getPlid()),
				HashMapDictionaryBuilder.<String, Object>put(
					Constants.SERVICE_RANKING, Integer.MAX_VALUE
				).put(
					"model.class.name", Layout.class.getName()
				).build());

		try {
			String inheritedStructuredDataJSON = JSONUtil.put(
				"enabled", true
			).put(
				"type", "Article"
			).toString();

			_testGetStructuredDataJSONObject(
				inheritedStructuredDataJSON, null, layout);

			_addLayoutSEOStructuredData(draftLayout);
			_addLayoutSEOStructuredData(layout);

			String structuredDataJSON = JSONUtil.put(
				"enabled", false
			).put(
				"type", "Event"
			).toString();

			_testGetStructuredDataJSONObject(
				null, structuredDataJSON, draftLayout);
			_testGetStructuredDataJSONObject(null, structuredDataJSON, layout);

			_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
				draftLayout.getCompanyId(),
				_classNameLocalService.getClassNameId(Layout.class),
				draftLayout.getPlid());

			_testGetStructuredDataJSONObject(
				inheritedStructuredDataJSON, null, layout);
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	private void _addLayoutSEOStructuredData(Layout layout) throws Exception {
		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), layout.getGroupId(),
			_classNameLocalService.getClassNameId(Layout.class),
			layout.getPlid(),
			JSONUtil.put(
				"type", "Event"
			).toString(),
			false, ServiceContextTestUtil.getServiceContext());
	}

	private void _testGetStructuredDataJSONObject(
			String expectedInheritedStructuredDataJSON,
			String expectedStructuredDataJSON, Layout layout)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY,
			ContentLayoutTestUtil.getThemeDisplay(
				_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
				layout.getGroup(), layout));
		mockLiferayPortletRenderRequest.setParameter(
			"selPlid", String.valueOf(layout.getPlid()));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_REQUEST,
			mockLiferayPortletRenderRequest);
		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_RESPONSE,
			new MockLiferayPortletRenderResponse());

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					_screenNavigationEntry, "servletContext",
					new MockServletContext())) {

			_screenNavigationEntry.render(
				mockHttpServletRequest, new MockHttpServletResponse());
		}

		Object layoutsSEODisplayContext = mockHttpServletRequest.getAttribute(
			"LAYOUT_PAGE_LAYOUT_SEO_DISPLAY_CONTEXT");

		Assert.assertEquals(
			expectedInheritedStructuredDataJSON,
			Objects.toString(
				ReflectionTestUtil.invoke(
					layoutsSEODisplayContext,
					"getInheritedStructuredDataJSONObject", new Class<?>[0]),
				null));
		Assert.assertEquals(
			expectedStructuredDataJSON,
			Objects.toString(
				ReflectionTestUtil.invoke(
					layoutsSEODisplayContext, "getStructuredDataJSONObject",
					new Class<?>[0]),
				null));
	}

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

	@Inject(
		filter = "component.name=com.liferay.layout.seo.web.internal.frontend.taglib.servlet.taglib.LayoutOpenGraphScreenNavigationEntry"
	)
	private ScreenNavigationEntry<Layout> _screenNavigationEntry;

	private static class TestLayoutSEOStructuredDataProvider
		implements LayoutSEOStructuredDataProvider {

		public TestLayoutSEOStructuredDataProvider(
			LayoutSEOStructuredData layoutSEOStructuredData, long plid) {

			_layoutSEOStructuredData = layoutSEOStructuredData;
			_plid = plid;
		}

		@Override
		public LayoutSEOStructuredData getLayoutSEOStructuredData(
			long classPK) {

			if (classPK != _plid) {
				return null;
			}

			return _layoutSEOStructuredData;
		}

		@Override
		public String getTimeZoneId(
			long classPK, String infoFieldName, User user) {

			return null;
		}

		@Override
		public boolean isSupported(long classPK) {
			return true;
		}

		private final LayoutSEOStructuredData _layoutSEOStructuredData;
		private final long _plid;

	}

}