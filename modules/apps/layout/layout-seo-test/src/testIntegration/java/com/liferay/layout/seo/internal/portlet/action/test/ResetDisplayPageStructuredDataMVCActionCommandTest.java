/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.servlet.SessionMessages;
import com.liferay.portal.kernel.test.portlet.MockActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mikel Lorza
 */
@FeatureFlags(featureFlags = @FeatureFlag("LPD-114736"))
@RunWith(Arquillian.class)
public class ResetDisplayPageStructuredDataMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testProcessAction() throws Exception {
		ObjectFolder objectFolder =
			_objectFolderLocalService.getObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"A" + RandomTestUtil.randomString(),
				ListUtil.fromArray(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						RandomTestUtil.randomString(), "text")),
				objectFolder.getObjectFolderId(),
				ObjectDefinitionConstants.SCOPE_DEPOT,
				TestPropsValues.getUserId());

		Group group = GroupTestUtil.addGroup();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				group.getGroupId(),
				_classNameLocalService.getClassNameId(
					objectDefinition.getClassName()),
				null);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		_addLayoutSEOStructuredData(layout.getPlid());

		Layout draftLayout = layout.fetchDraftLayout();

		_addLayoutSEOStructuredData(draftLayout.getPlid());

		PrincipalException.MustHavePermission mustHavePermission =
			(PrincipalException.MustHavePermission)
				_testProcessActionWithException(
					PrincipalException.MustHavePermission.class, layout,
					UserTestUtil.addUser());

		Assert.assertArrayEquals(
			new String[] {ActionKeys.UPDATE}, mustHavePermission.actionId);
		Assert.assertEquals(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			mustHavePermission.resourceId);
		Assert.assertEquals(
			LayoutPageTemplateEntry.class.getName(),
			mustHavePermission.resourceName);

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-114736")) {

			_testProcessActionWithException(
				UnsupportedOperationException.class, layout,
				TestPropsValues.getUser());
		}

		objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition();

		layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				group.getGroupId(),
				_classNameLocalService.getClassNameId(
					objectDefinition.getClassName()),
				null);

		_testProcessActionWithException(
			UnsupportedOperationException.class,
			_layoutLocalService.getLayout(layoutPageTemplateEntry.getPlid()),
			TestPropsValues.getUser());

		_testProcessActionWithException(
			UnsupportedOperationException.class,
			LayoutTestUtil.addTypeContentLayout(group),
			TestPropsValues.getUser());

		Assert.assertNotNull(
			_fetchLayoutSEOStructuredData(draftLayout.getPlid()));

		_testProcessAction(draftLayout, layout);

		_addLayoutSEOStructuredData(draftLayout.getPlid());

		_testProcessAction(draftLayout, draftLayout);

		Assert.assertNotNull(_fetchLayoutSEOStructuredData(layout.getPlid()));
	}

	private void _addLayoutSEOStructuredData(long plid) throws Exception {
		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
			_classNameLocalService.getClassNameId(Layout.class), plid,
			JSONUtil.put(
				"type", "Article"
			).toString(),
			true, ServiceContextTestUtil.getServiceContext());
	}

	private LayoutSEOStructuredData _fetchLayoutSEOStructuredData(long plid)
		throws Exception {

		return _layoutSEOStructuredDataLocalService.
			fetchLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(),
				_classNameLocalService.getClassNameId(Layout.class), plid);
	}

	private MockLiferayPortletActionRequest _processAction(
			Layout layout, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
			layout.getGroup(),
			_layoutLocalService.getLayout(
				_portal.getControlPanelPlid(TestPropsValues.getCompanyId())));

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setUser(user);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletActionRequest.setParameter(
			"groupId", String.valueOf(layout.getGroupId()));
		mockLiferayPortletActionRequest.setParameter(
			"layoutId", String.valueOf(layout.getLayoutId()));
		mockLiferayPortletActionRequest.setParameter(
			"privateLayout", String.valueOf(layout.isPrivateLayout()));

		String redirect = "/" + RandomTestUtil.randomString();

		mockLiferayPortletActionRequest.setParameter("redirect", redirect);

		MockActionResponse mockActionResponse = new MockActionResponse();

		_mvcActionCommand.processAction(
			mockLiferayPortletActionRequest, mockActionResponse);

		Assert.assertEquals(
			redirect,
			mockLiferayPortletActionRequest.getAttribute(WebKeys.REDIRECT));
		Assert.assertNull(mockActionResponse.getRedirectedUrl());

		return mockLiferayPortletActionRequest;
	}

	private void _testProcessAction(Layout draftLayout, Layout layout)
		throws Exception {

		_layoutLocalService.updateStatus(
			TestPropsValues.getUserId(), draftLayout.getPlid(),
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_processAction(layout, TestPropsValues.getUser());

		Assert.assertTrue(
			SessionMessages.contains(
				mockLiferayPortletActionRequest, "layoutUpdated"));

		Assert.assertNull(_fetchLayoutSEOStructuredData(draftLayout.getPlid()));

		draftLayout = _layoutLocalService.getLayout(draftLayout.getPlid());

		Assert.assertEquals(
			WorkflowConstants.STATUS_DRAFT, draftLayout.getStatus());
	}

	private Throwable _testProcessActionWithException(
		Class<?> expectedClass, Layout layout, User user) {

		PortletException portletException = Assert.assertThrows(
			PortletException.class, () -> _processAction(layout, user));

		Throwable throwable = portletException.getCause();

		Assert.assertEquals(expectedClass, throwable.getClass());

		return throwable;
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
		filter = "mvc.command.name=/layout/reset_display_page_structured_data"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

	@Inject
	private Portal _portal;

}