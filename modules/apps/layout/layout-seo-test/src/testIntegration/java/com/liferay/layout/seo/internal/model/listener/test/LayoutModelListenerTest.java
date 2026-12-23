/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.seo.model.LayoutSEOEntry;
import com.liferay.layout.seo.model.LayoutSEOEntryCustomMetaTagProperty;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.service.LayoutSEOEntryLocalService;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alicia García
 */
@RunWith(Arquillian.class)
public class LayoutModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testOnBeforeRemove() throws Exception {
		_testOnBeforeRemoveWithLayoutSEOEntry();
		_testOnBeforeRemoveWithLayoutSEOStructuredData();
	}

	private void _addLayoutSEOStructuredData(Layout layout) throws Exception {
		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), layout.getGroupId(),
			_classNameLocalService.getClassNameId(Layout.class),
			layout.getPlid(),
			JSONUtil.put(
				"type", "Article"
			).toString(),
			true, ServiceContextTestUtil.getServiceContext());
	}

	private LayoutSEOStructuredData _fetchLayoutSEOStructuredData(
		Layout layout) {

		return _layoutSEOStructuredDataLocalService.
			fetchLayoutSEOStructuredData(
				layout.getCompanyId(),
				_classNameLocalService.getClassNameId(Layout.class),
				layout.getPlid());
	}

	private void _testOnBeforeRemoveWithLayoutSEOEntry() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), RandomTestUtil.randomString(),
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID);

		LayoutSEOEntry layoutSEOEntry =
			_layoutSEOEntryLocalService.updateLayoutSEOEntry(
				layout.getUserId(), layout.getGroupId(),
				layout.isPrivateLayout(), layout.getLayoutId(), false,
				Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		_layoutSEOEntryLocalService.updateCustomMetaTags(
			TestPropsValues.getUserId(), layout.getGroupId(), false,
			layout.getLayoutId(),
			Arrays.asList(
				new LayoutSEOEntryCustomMetaTagProperty(
					Collections.singletonMap(
						LocaleUtil.getSiteDefault(), "content1"),
					"property1"),
				new LayoutSEOEntryCustomMetaTagProperty(
					Collections.singletonMap(
						LocaleUtil.getSiteDefault(), "content2"),
					"property2")),
			ServiceContextTestUtil.getServiceContext(
				layout.getGroupId(), TestPropsValues.getUserId()));

		_layoutLocalService.deleteLayout(layout);

		Assert.assertNull(
			_layoutSEOEntryLocalService.fetchLayoutSEOEntry(
				layoutSEOEntry.getLayoutSEOEntryId()));
		Assert.assertTrue(
			ListUtil.isEmpty(
				_layoutSEOEntryLocalService.getLayoutSEOEntryCustomMetaTags(
					layoutSEOEntry.getGroupId(),
					layoutSEOEntry.getLayoutSEOEntryId())));
	}

	private void _testOnBeforeRemoveWithLayoutSEOStructuredData()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				_group.getGroupId());

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		_addLayoutSEOStructuredData(layout);

		Layout draftLayout = layout.fetchDraftLayout();

		_addLayoutSEOStructuredData(draftLayout);

		_layoutLocalService.deleteLayout(layout);

		Assert.assertNull(_fetchLayoutSEOStructuredData(draftLayout));
		Assert.assertNull(_fetchLayoutSEOStructuredData(layout));
	}

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSEOEntryLocalService _layoutSEOEntryLocalService;

	@Inject
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

}