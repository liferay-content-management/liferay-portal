/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.categories.item.selector.web.internal.display.context;

import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetVocabularyLocalServiceUtil;
import com.liferay.asset.kernel.service.AssetVocabularyServiceUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.Collections;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jürgen Kappler
 */
public class SelectAssetCategoryInfoItemDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			_themeDisplay.getPermissionChecker()
		).thenReturn(
			_permissionChecker
		);
	}

	@After
	public void tearDown() {
		_assetVocabularyLocalServiceUtilMockedStatic.close();
		_assetVocabularyServiceUtilMockedStatic.close();
	}

	@Test
	@TestInfo("LPD-121541")
	public void testGetVocabularyIds() {
		long vocabularyId1 = _mockAssetVocabulary(true);
		long vocabularyId2 = _mockAssetVocabulary(false);
		long vocabularyId3 = _mockAssetVocabulary(true);

		SelectAssetCategoryInfoItemDisplayContext
			selectAssetCategoryInfoItemDisplayContext =
				_getSelectAssetCategoryInfoItemDisplayContext(
					vocabularyId3, vocabularyId2, RandomTestUtil.randomLong(),
					vocabularyId1);

		Assert.assertEquals(
			Arrays.asList(vocabularyId3, vocabularyId1),
			selectAssetCategoryInfoItemDisplayContext.getVocabularyIds());

		selectAssetCategoryInfoItemDisplayContext =
			_getSelectAssetCategoryInfoItemDisplayContext(
				vocabularyId2, RandomTestUtil.randomLong());

		Assert.assertEquals(
			Collections.emptyList(),
			selectAssetCategoryInfoItemDisplayContext.getVocabularyIds());

		_assetVocabularyServiceUtilMockedStatic.verifyNoInteractions();
	}

	private SelectAssetCategoryInfoItemDisplayContext
		_getSelectAssetCategoryInfoItemDisplayContext(long... vocabularyIds) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _themeDisplay);

		for (long vocabularyId : vocabularyIds) {
			mockHttpServletRequest.addParameter(
				"vocabularyIds", String.valueOf(vocabularyId));
		}

		return new SelectAssetCategoryInfoItemDisplayContext(
			mockHttpServletRequest, null, null, null);
	}

	private long _mockAssetVocabulary(boolean viewPermission) {
		AssetVocabulary assetVocabulary = Mockito.mock(AssetVocabulary.class);

		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			assetVocabulary.getGroupId()
		).thenReturn(
			groupId
		);

		long vocabularyId = RandomTestUtil.randomLong();

		Mockito.when(
			assetVocabulary.getVocabularyId()
		).thenReturn(
			vocabularyId
		);

		_assetVocabularyLocalServiceUtilMockedStatic.when(
			() -> AssetVocabularyLocalServiceUtil.fetchAssetVocabulary(
				vocabularyId)
		).thenReturn(
			assetVocabulary
		);

		Mockito.when(
			_permissionChecker.hasPermission(
				groupId, AssetVocabulary.class.getName(), vocabularyId,
				ActionKeys.VIEW)
		).thenReturn(
			viewPermission
		);

		return vocabularyId;
	}

	private final MockedStatic<AssetVocabularyLocalServiceUtil>
		_assetVocabularyLocalServiceUtilMockedStatic = Mockito.mockStatic(
			AssetVocabularyLocalServiceUtil.class);
	private final MockedStatic<AssetVocabularyServiceUtil>
		_assetVocabularyServiceUtilMockedStatic = Mockito.mockStatic(
			AssetVocabularyServiceUtil.class);
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final ThemeDisplay _themeDisplay = Mockito.mock(ThemeDisplay.class);

}