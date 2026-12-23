/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.layout.seo.provider.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.field.builder.DateTimeObjectFieldBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.service.ObjectFieldSettingLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.TimeZoneUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Arrays;
import java.util.Collections;
import java.util.TimeZone;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mikel Lorza
 */
@RunWith(Arquillian.class)
public class CMSObjectDefinitionLayoutSEOStructuredDataProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetLayoutSEOStructuredData() throws Exception {

		// CMS object definition

		ObjectFolder objectFolder =
			_objectFolderLocalService.getObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition1 =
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

		Assert.assertNull(
			_layoutSEOStructuredDataProvider.getLayoutSEOStructuredData(
				objectDefinition1.getObjectDefinitionId()));

		LayoutSEOStructuredData layoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.
				addOrUpdateLayoutSEOStructuredData(
					TestPropsValues.getUserId(), 0,
					_classNameLocalService.getClassNameId(
						ObjectDefinition.class),
					objectDefinition1.getObjectDefinitionId(),
					JSONUtil.put(
						"type", "Article"
					).toString(),
					true, ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			layoutSEOStructuredData,
			_layoutSEOStructuredDataProvider.getLayoutSEOStructuredData(
				objectDefinition1.getObjectDefinitionId()));

		// Missing object definition

		Assert.assertNull(
			_layoutSEOStructuredDataProvider.getLayoutSEOStructuredData(
				RandomTestUtil.nextLong()));

		// Object definition outside the CMS

		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), 0,
			_classNameLocalService.getClassNameId(ObjectDefinition.class),
			objectDefinition2.getObjectDefinitionId(),
			JSONUtil.put(
				"type", "Article"
			).toString(),
			true, ServiceContextTestUtil.getServiceContext());

		Assert.assertNull(
			_layoutSEOStructuredDataProvider.getLayoutSEOStructuredData(
				objectDefinition2.getObjectDefinitionId()));
	}

	@Test
	public void testGetTimeZoneId() throws Exception {
		ObjectFolder objectFolder =
			_objectFolderLocalService.getObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"A" + RandomTestUtil.randomString(),
				Arrays.asList(
					new DateTimeObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"convertToUTCDateTime"
					).objectFieldSettings(
						Collections.singletonList(
							_createObjectFieldSetting(
								ObjectFieldSettingConstants.
									VALUE_CONVERT_TO_UTC))
					).build(),
					new DateTimeObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"useInputAsEnteredDateTime"
					).objectFieldSettings(
						Collections.singletonList(
							_createObjectFieldSetting(
								ObjectFieldSettingConstants.
									VALUE_USE_INPUT_AS_ENTERED))
					).build(),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						RandomTestUtil.randomString(), "text")),
				objectFolder.getObjectFolderId(),
				ObjectDefinitionConstants.SCOPE_DEPOT,
				TestPropsValues.getUserId());

		User user = UserTestUtil.addUser();

		user.setTimeZoneId("Europe/Madrid");

		Assert.assertEquals(
			"Europe/Madrid",
			_layoutSEOStructuredDataProvider.getTimeZoneId(
				objectDefinition.getObjectDefinitionId(),
				"convertToUTCDateTime", user));

		TimeZone timeZone = TimeZoneUtil.getDefault();

		Assert.assertEquals(
			timeZone.getID(),
			_layoutSEOStructuredDataProvider.getTimeZoneId(
				objectDefinition.getObjectDefinitionId(), "displayDate", user));

		Assert.assertNull(
			_layoutSEOStructuredDataProvider.getTimeZoneId(
				objectDefinition.getObjectDefinitionId(), "text", user));
		Assert.assertNull(
			_layoutSEOStructuredDataProvider.getTimeZoneId(
				objectDefinition.getObjectDefinitionId(),
				"useInputAsEnteredDateTime", user));
		Assert.assertNull(
			_layoutSEOStructuredDataProvider.getTimeZoneId(
				RandomTestUtil.nextLong(), "convertToUTCDateTime", user));
	}

	@Test
	public void testIsSupported() throws Exception {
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

		Assert.assertTrue(
			_layoutSEOStructuredDataProvider.isSupported(
				objectDefinition.getObjectDefinitionId()));

		objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition();

		Assert.assertFalse(
			_layoutSEOStructuredDataProvider.isSupported(
				objectDefinition.getObjectDefinitionId()));

		Assert.assertFalse(
			_layoutSEOStructuredDataProvider.isSupported(
				RandomTestUtil.nextLong()));
	}

	private ObjectFieldSetting _createObjectFieldSetting(String value) {
		ObjectFieldSetting objectFieldSetting =
			_objectFieldSettingLocalService.createObjectFieldSetting(0);

		objectFieldSetting.setName(
			ObjectFieldSettingConstants.NAME_TIME_STORAGE);
		objectFieldSetting.setValue(value);

		return objectFieldSetting;
	}

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.layout.seo.provider.CMSObjectDefinitionLayoutSEOStructuredDataProvider"
	)
	private LayoutSEOStructuredDataProvider _layoutSEOStructuredDataProvider;

	@Inject
	private ObjectFieldSettingLocalService _objectFieldSettingLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

}