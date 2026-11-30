/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.util;

import com.liferay.object.entry.folder.subscription.util.ObjectEntryFolderSubscriptionUtil;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionRegistryUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.subscription.service.SubscriptionLocalServiceUtil;

import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jan Brychta
 */
public class ObjectEntryFolderUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetSubscriptionProps() throws Exception {
		_testGetSubscriptionPropsSubscribed();
		_testGetSubscriptionPropsSubscribedToParentFolder();
		_testGetSubscriptionPropsUnsubscribed();
		_testGetSubscriptionPropsWithoutFeatureFlag();
		_testGetSubscriptionPropsWithoutObjectEntryFolder();
		_testGetSubscriptionPropsWithoutSubscribePermission();
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
		long companyId, PermissionChecker permissionChecker, long userId) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			themeDisplay.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			themeDisplay.getPathMain()
		).thenReturn(
			StringPool.BLANK
		);

		Mockito.when(
			themeDisplay.getPermissionChecker()
		).thenReturn(
			permissionChecker
		);

		Mockito.when(
			themeDisplay.getPortalURL()
		).thenReturn(
			StringPool.BLANK
		);

		Mockito.when(
			themeDisplay.getUserId()
		).thenReturn(
			userId
		);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockHttpServletRequest;
	}

	private ObjectEntryFolder _getObjectEntryFolder(
		long groupId, long objectEntryFolderId) {

		ObjectEntryFolder objectEntryFolder = Mockito.mock(
			ObjectEntryFolder.class);

		Mockito.when(
			objectEntryFolder.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			objectEntryFolder.getObjectEntryFolderId()
		).thenReturn(
			objectEntryFolderId
		);

		return objectEntryFolder;
	}

	private void _testGetSubscriptionPropsSubscribed() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();
		long objectEntryFolderId = RandomTestUtil.randomLong();
		long userId = RandomTestUtil.randomLong();

		ObjectEntryFolder objectEntryFolder = _getObjectEntryFolder(
			groupId, objectEntryFolderId);

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(companyId, permissionChecker, userId);

		ModelResourcePermission<ObjectEntryFolder> modelResourcePermission =
			Mockito.mock(ModelResourcePermission.class);

		Mockito.when(
			modelResourcePermission.contains(
				permissionChecker, objectEntryFolder, ActionKeys.SUBSCRIBE)
		).thenReturn(
			true
		);

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class);
			MockedStatic<ModelResourcePermissionRegistryUtil>
				modelResourcePermissionRegistryUtilMockedStatic =
					Mockito.mockStatic(
						ModelResourcePermissionRegistryUtil.class);
			MockedStatic<SubscriptionLocalServiceUtil>
				subscriptionLocalServiceUtilMockedStatic = Mockito.mockStatic(
					SubscriptionLocalServiceUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(companyId, "LPD-103654")
			).thenReturn(
				true
			);

			modelResourcePermissionRegistryUtilMockedStatic.when(
				() ->
					ModelResourcePermissionRegistryUtil.
						getModelResourcePermission(
							ObjectEntryFolder.class.getName())
			).thenReturn(
				modelResourcePermission
			);

			subscriptionLocalServiceUtilMockedStatic.when(
				() -> SubscriptionLocalServiceUtil.isSubscribed(
					companyId, userId, ObjectEntryFolder.class.getName(),
					objectEntryFolderId)
			).thenReturn(
				true
			);

			Map<String, Object> subscriptionProps =
				ObjectEntryFolderUtil.getSubscriptionProps(
					mockHttpServletRequest, objectEntryFolder);

			Assert.assertEquals(
				Boolean.TRUE, subscriptionProps.get("hasSubscribePermission"));
			Assert.assertEquals(
				Boolean.TRUE, subscriptionProps.get("isSubscribed"));
			Assert.assertEquals(
				Boolean.FALSE,
				subscriptionProps.get("subscribedToParentFolder"));
			Assert.assertEquals(
				GroupConstants.CMS_FRIENDLY_URL +
					"/subscribe_folder?objectEntryFolderId=" +
						objectEntryFolderId,
				subscriptionProps.get("subscribeURL"));
		}
	}

	private void _testGetSubscriptionPropsSubscribedToParentFolder()
		throws Exception {

		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();
		long objectEntryFolderId = RandomTestUtil.randomLong();
		long userId = RandomTestUtil.randomLong();

		ObjectEntryFolder objectEntryFolder = _getObjectEntryFolder(
			groupId, objectEntryFolderId);

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(companyId, permissionChecker, userId);

		ModelResourcePermission<ObjectEntryFolder> modelResourcePermission =
			Mockito.mock(ModelResourcePermission.class);

		Mockito.when(
			modelResourcePermission.contains(
				permissionChecker, objectEntryFolder, ActionKeys.SUBSCRIBE)
		).thenReturn(
			true
		);

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class);
			MockedStatic<ModelResourcePermissionRegistryUtil>
				modelResourcePermissionRegistryUtilMockedStatic =
					Mockito.mockStatic(
						ModelResourcePermissionRegistryUtil.class);
			MockedStatic<ObjectEntryFolderSubscriptionUtil>
				objectEntryFolderSubscriptionUtilMockedStatic =
					Mockito.mockStatic(ObjectEntryFolderSubscriptionUtil.class);
			MockedStatic<SubscriptionLocalServiceUtil>
				subscriptionLocalServiceUtilMockedStatic = Mockito.mockStatic(
					SubscriptionLocalServiceUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(companyId, "LPD-103654")
			).thenReturn(
				true
			);

			modelResourcePermissionRegistryUtilMockedStatic.when(
				() ->
					ModelResourcePermissionRegistryUtil.
						getModelResourcePermission(
							ObjectEntryFolder.class.getName())
			).thenReturn(
				modelResourcePermission
			);

			objectEntryFolderSubscriptionUtilMockedStatic.when(
				() ->
					ObjectEntryFolderSubscriptionUtil.
						isSubscribedToObjectEntryFolder(
							companyId, groupId, objectEntryFolderId, userId)
			).thenReturn(
				true
			);

			subscriptionLocalServiceUtilMockedStatic.when(
				() -> SubscriptionLocalServiceUtil.isSubscribed(
					companyId, userId, ObjectEntryFolder.class.getName(),
					objectEntryFolderId)
			).thenReturn(
				false
			);

			Map<String, Object> subscriptionProps =
				ObjectEntryFolderUtil.getSubscriptionProps(
					mockHttpServletRequest, objectEntryFolder);

			Assert.assertEquals(
				Boolean.FALSE, subscriptionProps.get("isSubscribed"));
			Assert.assertEquals(
				Boolean.TRUE,
				subscriptionProps.get("subscribedToParentFolder"));
		}
	}

	private void _testGetSubscriptionPropsUnsubscribed() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();
		long objectEntryFolderId = RandomTestUtil.randomLong();
		long userId = RandomTestUtil.randomLong();

		ObjectEntryFolder objectEntryFolder = _getObjectEntryFolder(
			groupId, objectEntryFolderId);

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(companyId, permissionChecker, userId);

		ModelResourcePermission<ObjectEntryFolder> modelResourcePermission =
			Mockito.mock(ModelResourcePermission.class);

		Mockito.when(
			modelResourcePermission.contains(
				permissionChecker, objectEntryFolder, ActionKeys.SUBSCRIBE)
		).thenReturn(
			true
		);

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class);
			MockedStatic<ModelResourcePermissionRegistryUtil>
				modelResourcePermissionRegistryUtilMockedStatic =
					Mockito.mockStatic(
						ModelResourcePermissionRegistryUtil.class);
			MockedStatic<ObjectEntryFolderSubscriptionUtil>
				objectEntryFolderSubscriptionUtilMockedStatic =
					Mockito.mockStatic(ObjectEntryFolderSubscriptionUtil.class);
			MockedStatic<SubscriptionLocalServiceUtil>
				subscriptionLocalServiceUtilMockedStatic = Mockito.mockStatic(
					SubscriptionLocalServiceUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(companyId, "LPD-103654")
			).thenReturn(
				true
			);

			modelResourcePermissionRegistryUtilMockedStatic.when(
				() ->
					ModelResourcePermissionRegistryUtil.
						getModelResourcePermission(
							ObjectEntryFolder.class.getName())
			).thenReturn(
				modelResourcePermission
			);

			objectEntryFolderSubscriptionUtilMockedStatic.when(
				() ->
					ObjectEntryFolderSubscriptionUtil.
						isSubscribedToObjectEntryFolder(
							companyId, groupId, objectEntryFolderId, userId)
			).thenReturn(
				false
			);

			subscriptionLocalServiceUtilMockedStatic.when(
				() -> SubscriptionLocalServiceUtil.isSubscribed(
					companyId, userId, ObjectEntryFolder.class.getName(),
					objectEntryFolderId)
			).thenReturn(
				false
			);

			Map<String, Object> subscriptionProps =
				ObjectEntryFolderUtil.getSubscriptionProps(
					mockHttpServletRequest, objectEntryFolder);

			Assert.assertEquals(
				Boolean.FALSE, subscriptionProps.get("isSubscribed"));
			Assert.assertEquals(
				Boolean.FALSE,
				subscriptionProps.get("subscribedToParentFolder"));
		}
	}

	private void _testGetSubscriptionPropsWithoutFeatureFlag()
		throws Exception {

		long companyId = RandomTestUtil.randomLong();

		ObjectEntryFolder objectEntryFolder = _getObjectEntryFolder(
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong());

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(
				companyId, Mockito.mock(PermissionChecker.class),
				RandomTestUtil.randomLong());

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(companyId, "LPD-103654")
			).thenReturn(
				false
			);

			Map<String, Object> subscriptionProps =
				ObjectEntryFolderUtil.getSubscriptionProps(
					mockHttpServletRequest, objectEntryFolder);

			Assert.assertEquals(
				Boolean.FALSE, subscriptionProps.get("hasSubscribePermission"));
			Assert.assertEquals(
				Boolean.FALSE, subscriptionProps.get("isSubscribed"));
			Assert.assertEquals(
				Boolean.FALSE,
				subscriptionProps.get("subscribedToParentFolder"));
			Assert.assertNull(subscriptionProps.get("subscribeURL"));
		}
	}

	private void _testGetSubscriptionPropsWithoutObjectEntryFolder()
		throws Exception {

		Map<String, Object> subscriptionProps =
			ObjectEntryFolderUtil.getSubscriptionProps(
				new MockHttpServletRequest(), null);

		Assert.assertEquals(
			Boolean.FALSE, subscriptionProps.get("hasSubscribePermission"));
		Assert.assertEquals(
			Boolean.FALSE, subscriptionProps.get("isSubscribed"));
		Assert.assertEquals(
			Boolean.FALSE, subscriptionProps.get("subscribedToParentFolder"));
		Assert.assertNull(subscriptionProps.get("subscribeURL"));
	}

	private void _testGetSubscriptionPropsWithoutSubscribePermission()
		throws Exception {

		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();
		long objectEntryFolderId = RandomTestUtil.randomLong();
		long userId = RandomTestUtil.randomLong();

		ObjectEntryFolder objectEntryFolder = _getObjectEntryFolder(
			groupId, objectEntryFolderId);

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(companyId, permissionChecker, userId);

		ModelResourcePermission<ObjectEntryFolder> modelResourcePermission =
			Mockito.mock(ModelResourcePermission.class);

		Mockito.when(
			modelResourcePermission.contains(
				permissionChecker, objectEntryFolder, ActionKeys.SUBSCRIBE)
		).thenReturn(
			false
		);

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class);
			MockedStatic<ModelResourcePermissionRegistryUtil>
				modelResourcePermissionRegistryUtilMockedStatic =
					Mockito.mockStatic(
						ModelResourcePermissionRegistryUtil.class);
			MockedStatic<ObjectEntryFolderSubscriptionUtil>
				objectEntryFolderSubscriptionUtilMockedStatic =
					Mockito.mockStatic(ObjectEntryFolderSubscriptionUtil.class);
			MockedStatic<SubscriptionLocalServiceUtil>
				subscriptionLocalServiceUtilMockedStatic = Mockito.mockStatic(
					SubscriptionLocalServiceUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(companyId, "LPD-103654")
			).thenReturn(
				true
			);

			modelResourcePermissionRegistryUtilMockedStatic.when(
				() ->
					ModelResourcePermissionRegistryUtil.
						getModelResourcePermission(
							ObjectEntryFolder.class.getName())
			).thenReturn(
				modelResourcePermission
			);

			objectEntryFolderSubscriptionUtilMockedStatic.when(
				() ->
					ObjectEntryFolderSubscriptionUtil.
						isSubscribedToObjectEntryFolder(
							companyId, groupId, objectEntryFolderId, userId)
			).thenReturn(
				false
			);

			subscriptionLocalServiceUtilMockedStatic.when(
				() -> SubscriptionLocalServiceUtil.isSubscribed(
					companyId, userId, ObjectEntryFolder.class.getName(),
					objectEntryFolderId)
			).thenReturn(
				false
			);

			Map<String, Object> subscriptionProps =
				ObjectEntryFolderUtil.getSubscriptionProps(
					mockHttpServletRequest, objectEntryFolder);

			Assert.assertEquals(
				Boolean.FALSE, subscriptionProps.get("hasSubscribePermission"));
			Assert.assertNotNull(subscriptionProps.get("subscribeURL"));
		}
	}

}