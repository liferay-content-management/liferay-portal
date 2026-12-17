/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.categories.item.selector.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.item.selector.ItemSelectorView;
import com.liferay.item.selector.criteria.info.item.criterion.InfoItemItemSelectorCriterion;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class SelectAssetCategoryInfoItemDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_depotEntry = _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			null, DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		_group = GroupTestUtil.addGroup();

		_user = UserTestUtil.addUser(_group.getGroupId());
	}

	@Test
	@TestInfo("LPD-121541")
	public void testGetVocabularyIds() throws Exception {
		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		AssetVocabulary assetVocabulary1 = AssetTestUtil.addVocabulary(
			_group.getGroupId());
		AssetVocabulary assetVocabulary2 = AssetTestUtil.addVocabulary(
			_group.getGroupId());
		AssetVocabulary assetVocabulary3 = AssetTestUtil.addVocabulary(
			_depotEntry.getGroupId());
		AssetVocabulary assetVocabulary4 = AssetTestUtil.addVocabulary(
			_depotEntry.getGroupId());

		Assert.assertEquals(
			Arrays.asList(
				assetVocabulary4.getVocabularyId(),
				assetVocabulary3.getVocabularyId(),
				assetVocabulary2.getVocabularyId(),
				assetVocabulary1.getVocabularyId()),
			_getVocabularyIds(
				assetVocabulary4, assetVocabulary3, assetVocabulary2,
				assetVocabulary1));

		_removeResourcePermissions(assetVocabulary2);
		_removeResourcePermissions(assetVocabulary4);

		Assert.assertEquals(
			Arrays.asList(
				assetVocabulary3.getVocabularyId(),
				assetVocabulary1.getVocabularyId()),
			_getVocabularyIds(
				assetVocabulary4, assetVocabulary3, assetVocabulary2,
				assetVocabulary1));
	}

	private Object _getSelectAssetCategoryInfoItemDisplayContext(
			AssetVocabulary... assetVocabularies)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay());

		for (AssetVocabulary assetVocabulary : assetVocabularies) {
			mockHttpServletRequest.addParameter(
				"vocabularyIds",
				String.valueOf(assetVocabulary.getVocabularyId()));
		}

		_itemSelectorView.renderHTML(
			mockHttpServletRequest, new MockHttpServletResponse(),
			new InfoItemItemSelectorCriterion(), new MockLiferayPortletURL(),
			RandomTestUtil.randomString(), true);

		return mockHttpServletRequest.getAttribute(
			"SELECT_ASSET_CATEGORY_INFO_ITEM_ITEM_SELECTOR_DISPLAY_CONTEXT");
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setUser(_user);

		return themeDisplay;
	}

	private List<Long> _getVocabularyIds(AssetVocabulary... assetVocabularies)
		throws Exception {

		return ReflectionTestUtil.invoke(
			_getSelectAssetCategoryInfoItemDisplayContext(assetVocabularies),
			"getVocabularyIds", new Class<?>[0]);
	}

	private void _removeResourcePermission(
			AssetVocabulary assetVocabulary, String roleName)
		throws Exception {

		RoleTestUtil.removeResourcePermission(
			roleName, AssetVocabulary.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(assetVocabulary.getVocabularyId()), ActionKeys.VIEW);
	}

	private void _removeResourcePermissions(AssetVocabulary assetVocabulary)
		throws Exception {

		_removeResourcePermission(assetVocabulary, RoleConstants.GUEST);
		_removeResourcePermission(assetVocabulary, RoleConstants.SITE_MEMBER);
		_removeResourcePermission(assetVocabulary, RoleConstants.USER);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(
		filter = "component.name=com.liferay.asset.categories.item.selector.web.internal.AssetCategoryInfoItemItemSelectorView",
		type = ItemSelectorView.class
	)
	private ItemSelectorView<InfoItemItemSelectorCriterion> _itemSelectorView;

	@DeleteAfterTestRun
	private User _user;

}