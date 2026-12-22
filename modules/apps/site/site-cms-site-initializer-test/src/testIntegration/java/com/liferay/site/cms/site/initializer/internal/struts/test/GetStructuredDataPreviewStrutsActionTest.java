/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.struts.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Mikel Lorza
 */
@FeatureFlags(featureFlags = @FeatureFlag("LPD-114736"))
@RunWith(Arquillian.class)
public class GetStructuredDataPreviewStrutsActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testExecute() throws Exception {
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
						ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT,
						ObjectFieldConstants.DB_TYPE_CLOB,
						RandomTestUtil.randomString(), "content"),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_DATE,
						ObjectFieldConstants.DB_TYPE_DATE,
						RandomTestUtil.randomString(), "eventDate"),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_INTEGER,
						ObjectFieldConstants.DB_TYPE_INTEGER,
						RandomTestUtil.randomString(), "price"),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						RandomTestUtil.randomString(), "title")),
				objectFolder.getObjectFolderId(),
				ObjectDefinitionConstants.SCOPE_DEPOT,
				TestPropsValues.getUserId());

		String structuredDataJSON = JSONUtil.put(
			"structuredDataProperties",
			JSONUtil.putAll(
				_getFieldKeyJSONObject("content", "description"),
				JSONUtil.put(
					"name", "location"
				).put(
					"structuredDataProperties",
					JSONUtil.putAll(
						_getFieldKeyJSONObject("unsavedField", "name"))
				).put(
					"type", "Place"
				),
				_getFieldKeyJSONObject("title", "name"),
				JSONUtil.put(
					"name", "offers"
				).put(
					"structuredDataProperties",
					JSONUtil.putAll(_getFieldKeyJSONObject("price", "price"))
				).put(
					"type", "Offer"
				),
				_getFieldKeyJSONObject("eventDate", "startDate"))
		).put(
			"type", "Event"
		).toString();

		String expectedJSON = JSONUtil.put(
			"@context", "https://schema.org"
		).put(
			"@type", "Event"
		).put(
			"description", "An evening of chamber music by the river."
		).put(
			"inLanguage", "es-ES"
		).put(
			"name", "Winter Concert in Bilbao"
		).put(
			"offers",
			JSONUtil.put(
				"@type", "Offer"
			).put(
				"price", 25
			)
		).put(
			"startDate", "2026-12-24"
		).put(
			"url", "https://www.example.com/web/site/sample"
		).toString();

		JSONAssert.assertEquals(
			expectedJSON,
			String.valueOf(
				_execute(
					objectDefinition.getObjectDefinitionId(),
					structuredDataJSON, TestPropsValues.getUser())),
			JSONCompareMode.STRICT);

		Assert.assertEquals(
			"{}",
			String.valueOf(
				_execute(
					objectDefinition.getObjectDefinitionId(), null,
					TestPropsValues.getUser())));

		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), 0,
			_classNameLocalService.getClassNameId(ObjectDefinition.class),
			objectDefinition.getObjectDefinitionId(), structuredDataJSON, true,
			ServiceContextTestUtil.getServiceContext());

		JSONAssert.assertEquals(
			expectedJSON,
			String.valueOf(
				_execute(
					objectDefinition.getObjectDefinitionId(), null,
					TestPropsValues.getUser())),
			JSONCompareMode.STRICT);

		JSONObject jsonObject = _execute(
			objectDefinition.getObjectDefinitionId(), structuredDataJSON,
			UserTestUtil.addUser());

		Assert.assertEquals(
			"An unexpected error occurred.", jsonObject.getString("error"));

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-114736")) {

			jsonObject = _execute(
				objectDefinition.getObjectDefinitionId(), structuredDataJSON,
				TestPropsValues.getUser());

			Assert.assertEquals(
				"An unexpected error occurred.", jsonObject.getString("error"));
		}
	}

	private JSONObject _execute(
			long objectDefinitionId, String structuredDataJSON, User user)
		throws Exception {

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLanguageId("en_US");
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setSignedIn(true);
		themeDisplay.setUser(user);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);
		mockHttpServletRequest.setParameter("languageId", "es_ES");
		mockHttpServletRequest.setParameter(
			"objectDefinitionId", String.valueOf(objectDefinitionId));
		mockHttpServletRequest.setParameter(
			"structuredData", structuredDataJSON);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_getStructuredDataPreviewStrutsAction.execute(
			mockHttpServletRequest, mockHttpServletResponse);

		return _jsonFactory.createJSONObject(
			mockHttpServletResponse.getContentAsString());
	}

	private JSONObject _getFieldKeyJSONObject(String fieldKey, String name) {
		return JSONUtil.put(
			"fieldKey", fieldKey
		).put(
			"name", name
		);
	}

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.struts.GetStructuredDataPreviewStrutsAction"
	)
	private StrutsAction _getStructuredDataPreviewStrutsAction;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

}