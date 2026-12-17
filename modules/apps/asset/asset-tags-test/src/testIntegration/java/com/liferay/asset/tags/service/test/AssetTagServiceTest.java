/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.tags.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.service.AssetTagLocalServiceUtil;
import com.liferay.asset.kernel.service.AssetTagServiceUtil;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalServiceUtil;
import com.liferay.depot.service.DepotEntryLocalServiceUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.sites.kernel.util.Sites;
import com.liferay.subscription.service.SubscriptionLocalServiceUtil;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Máté Thurzó
 */
@RunWith(Arquillian.class)
public class AssetTagServiceTest {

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
	public void testDeleteGroupTags() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		List<AssetTag> assetTags = AssetTagLocalServiceUtil.getGroupTags(
			_group.getGroupId());

		int initialTagsCount = assetTags.size();

		AssetTagLocalServiceUtil.addTag(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), serviceContext);
		AssetTagLocalServiceUtil.addTag(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), serviceContext);

		assetTags = AssetTagLocalServiceUtil.getGroupTags(_group.getGroupId());

		Assert.assertEquals(
			assetTags.toString(), initialTagsCount + 2, assetTags.size());

		AssetTagLocalServiceUtil.deleteGroupTags(_group.getGroupId());

		assetTags = AssetTagLocalServiceUtil.getGroupTags(_group.getGroupId());

		Assert.assertEquals(
			assetTags.toString(), initialTagsCount, assetTags.size());
	}

	@Test
	public void testGetGroupsTagsWithNoGroupIds() throws Exception {
		_addTag(_group);

		List<AssetTag> assetTags = AssetTagServiceUtil.getGroupsTags(
			new long[0]);

		Assert.assertTrue(assetTags.toString(), assetTags.isEmpty());
	}

	@Test
	public void testGetTagsCountWithNoGroupIds() throws Exception {
		AssetTag assetTag = _addTag(_group);

		Assert.assertEquals(
			0, AssetTagServiceUtil.getTagsCount(new long[0], null));
		Assert.assertEquals(
			0,
			AssetTagServiceUtil.getTagsCount(new long[0], assetTag.getName()));
	}

	@Test
	public void testGetTagsWithNoGroupIds() throws Exception {
		AssetTag assetTag = _addTag(_group);

		List<AssetTag> assetTags = AssetTagServiceUtil.getTags(
			new long[0], null, QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		Assert.assertTrue(assetTags.toString(), assetTags.isEmpty());

		assetTags = AssetTagServiceUtil.getTags(
			new long[0], assetTag.getName(), QueryUtil.ALL_POS,
			QueryUtil.ALL_POS);

		Assert.assertTrue(assetTags.toString(), assetTags.isEmpty());
	}

	@Test
	@TestInfo("LPD-110148")
	public void testMergeTags() throws Exception {
		AssetTag fromAssetTag = _addTag(_group);
		AssetTag toAssetTag = _addTag(_group);

		User user = UserTestUtil.addGroupAdminUser(_group);

		UserTestUtil.setUser(user);

		AssetTagServiceUtil.mergeTags(
			fromAssetTag.getTagId(), toAssetTag.getTagId());

		Assert.assertNull(
			AssetTagLocalServiceUtil.fetchAssetTag(fromAssetTag.getTagId()));

		UserLocalServiceUtil.deleteUser(user);
	}

	@Test
	@TestInfo("LPD-110148")
	public void testMergeTagsWithoutManageTagPermission() throws Exception {
		AssetTag fromAssetTag = _addTag(_group);

		Group group = GroupTestUtil.addGroup();

		AssetTag toAssetTag = _addTag(group);

		User user = UserTestUtil.addGroupAdminUser(_group);

		UserTestUtil.setUser(user);

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> AssetTagServiceUtil.mergeTags(
					fromAssetTag.getTagId(), toAssetTag.getTagId()));

		Assert.assertEquals(
			"com.liferay.asset.tags", mustHavePermission.resourceName);
		Assert.assertEquals(group.getGroupId(), mustHavePermission.resourceId);
		Assert.assertArrayEquals(
			new String[] {ActionKeys.MANAGE_TAG}, mustHavePermission.actionId);

		Assert.assertNotNull(
			AssetTagLocalServiceUtil.fetchAssetTag(fromAssetTag.getTagId()));

		GroupTestUtil.deleteGroup(group);
		UserLocalServiceUtil.deleteUser(user);
	}

	@Test
	@TestInfo("LPD-120839")
	public void testSearch() throws Exception {
		_testSearchWithCompanyGroup();
		_testSearchWithConnectedDepotEntry();
		_testSearchWithGroupFromAnotherCompany();
		_testSearchWithNonexistentGroup();
		_testSearchWithOpenSite();
		_testSearchWithParentSite();
		_testSearchWithPrivateSite();
		_testSearchWithRestrictedSite();
	}

	@Test
	@TestInfo("LPD-110165")
	public void testSubscribeTag() throws Exception {
		User adminUser = UserTestUtil.addGroupAdminUser(_group);
		AssetTag assetTag = _addTag(_group);
		User user = UserTestUtil.addUser();

		UserTestUtil.setUser(adminUser);

		AssertUtils.assertFailure(
			PrincipalException.class, null,
			() -> AssetTagServiceUtil.subscribeTag(
				user.getUserId(), _group.getGroupId(), assetTag.getTagId()));

		Assert.assertFalse(
			SubscriptionLocalServiceUtil.isSubscribed(
				_group.getCompanyId(), user.getUserId(),
				AssetTag.class.getName(), assetTag.getTagId()));

		AssetTagServiceUtil.subscribeTag(
			adminUser.getUserId(), _group.getGroupId(), assetTag.getTagId());

		Assert.assertTrue(
			SubscriptionLocalServiceUtil.isSubscribed(
				_group.getCompanyId(), adminUser.getUserId(),
				AssetTag.class.getName(), assetTag.getTagId()));
	}

	@Test
	@TestInfo("LPD-110165")
	public void testUnsubscribeTag() throws Exception {
		User adminUser = UserTestUtil.addGroupAdminUser(_group);
		AssetTag assetTag = _addTag(_group);
		User user = UserTestUtil.addUser();

		AssetTagLocalServiceUtil.subscribeTag(
			adminUser.getUserId(), _group.getGroupId(), assetTag.getTagId());
		AssetTagLocalServiceUtil.subscribeTag(
			user.getUserId(), _group.getGroupId(), assetTag.getTagId());

		UserTestUtil.setUser(adminUser);

		AssertUtils.assertFailure(
			PrincipalException.class, null,
			() -> AssetTagServiceUtil.unsubscribeTag(
				user.getUserId(), assetTag.getTagId()));

		Assert.assertTrue(
			SubscriptionLocalServiceUtil.isSubscribed(
				_group.getCompanyId(), user.getUserId(),
				AssetTag.class.getName(), assetTag.getTagId()));

		AssetTagServiceUtil.unsubscribeTag(
			adminUser.getUserId(), assetTag.getTagId());

		Assert.assertFalse(
			SubscriptionLocalServiceUtil.isSubscribed(
				_group.getCompanyId(), adminUser.getUserId(),
				AssetTag.class.getName(), assetTag.getTagId()));
	}

	private AssetTag _addTag(Group group) throws Exception {
		return AssetTagLocalServiceUtil.addTag(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private void _assertSearch(
			AssetTag assetTag, List<String> expectedTagNames, User user,
			long... groupIds)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_assertTagNames(
				expectedTagNames,
				AssetTagServiceUtil.search(
					groupIds, assetTag.getName(), QueryUtil.ALL_POS,
					QueryUtil.ALL_POS));
		}
	}

	private void _assertTagNames(
			List<String> expectedTagNames, JSONArray jsonArray)
		throws Exception {

		JSONArray expectedJSONArray = JSONUtil.toJSONArray(
			expectedTagNames,
			tagName -> JSONUtil.put(
				"text", tagName
			).put(
				"value", tagName
			));

		JSONAssert.assertEquals(
			expectedJSONArray.toString(), jsonArray.toString(),
			JSONCompareMode.STRICT);
	}

	private void _testSearchWithCompanyGroup() throws Exception {
		Company company = CompanyLocalServiceUtil.getCompany(
			TestPropsValues.getCompanyId());

		AssetTag assetTag = _addTag(company.getGroup());

		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			UserTestUtil.addUser(_group.getGroupId()), company.getGroupId());
		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			company.getGuestUser(), company.getGroupId());
	}

	private void _testSearchWithConnectedDepotEntry() throws Exception {
		DepotEntry depotEntry = DepotEntryLocalServiceUtil.addDepotEntry(
			Collections.singletonMap(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()),
			Collections.singletonMap(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		DepotEntryGroupRelLocalServiceUtil.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), _group.getGroupId());

		AssetTag assetTag = _addTag(depotEntry.getGroup());

		_assertSearch(
			assetTag, Collections.emptyList(),
			UserLocalServiceUtil.getGuestUser(_group.getCompanyId()),
			depotEntry.getGroupId(), _group.getGroupId());
		_assertSearch(
			assetTag, Collections.emptyList(), UserTestUtil.addUser(),
			depotEntry.getGroupId(), _group.getGroupId());
		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			UserTestUtil.addUser(_group.getGroupId()), depotEntry.getGroupId(),
			_group.getGroupId());
	}

	private void _testSearchWithGroupFromAnotherCompany() throws Exception {
		_company = CompanyTestUtil.addCompany();

		Group group = GroupTestUtil.addGroupToCompany(_company.getCompanyId());
		User user = UserTestUtil.getAdminUser(_company.getCompanyId());

		AssetTag assetTag = AssetTagLocalServiceUtil.addTag(
			null, user.getUserId(), group.getGroupId(),
			RandomTestUtil.randomString(), new ServiceContext());

		_assertSearch(
			assetTag, Collections.emptyList(), TestPropsValues.getUser(),
			group.getGroupId());
		_assertSearch(
			assetTag, Collections.emptyList(),
			UserLocalServiceUtil.getGuestUser(_group.getCompanyId()),
			group.getGroupId());
		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			_company.getGuestUser(), group.getGroupId());
	}

	private void _testSearchWithNonexistentGroup() throws Exception {
		AssetTag assetTag = _addTag(_group);

		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			TestPropsValues.getUser(), _group.getGroupId(),
			RandomTestUtil.randomLong());
	}

	private void _testSearchWithOpenSite() throws Exception {
		AssetTag assetTag = _addTag(_group);

		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			UserLocalServiceUtil.getGuestUser(_group.getCompanyId()),
			_group.getGroupId());
		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			UserTestUtil.addUser(_group.getGroupId()), _group.getGroupId());
	}

	private void _testSearchWithParentSite() throws Exception {
		Group parentGroup = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_PRIVATE);

		AssetTag assetTag = _addTag(parentGroup);

		Group childGroup = GroupTestUtil.addGroup(parentGroup.getGroupId());

		User guestUser = UserLocalServiceUtil.getGuestUser(
			childGroup.getCompanyId());
		User user = UserTestUtil.addUser(childGroup.getGroupId());

		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()), guestUser,
			childGroup.getGroupId(), parentGroup.getGroupId());
		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()), user,
			childGroup.getGroupId(), parentGroup.getGroupId());

		_assertSearch(
			assetTag, Collections.emptyList(), guestUser,
			parentGroup.getGroupId());
		_assertSearch(
			assetTag, Collections.emptyList(), user, parentGroup.getGroupId());

		UnicodeProperties unicodeProperties =
			parentGroup.getTypeSettingsProperties();

		unicodeProperties.setProperty(
			"contentSharingWithChildrenEnabled",
			String.valueOf(Sites.CONTENT_SHARING_WITH_CHILDREN_DISABLED));

		GroupLocalServiceUtil.updateGroup(
			parentGroup.getGroupId(), unicodeProperties.toString());

		_assertSearch(
			assetTag, Collections.emptyList(), guestUser,
			childGroup.getGroupId(), parentGroup.getGroupId());
		_assertSearch(
			assetTag, Collections.emptyList(), user, childGroup.getGroupId(),
			parentGroup.getGroupId());
	}

	private void _testSearchWithPrivateSite() throws Exception {
		Group group = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_PRIVATE);

		AssetTag assetTag = _addTag(group);
		User guestUser = UserLocalServiceUtil.getGuestUser(
			group.getCompanyId());

		_assertSearch(
			assetTag, Collections.emptyList(), guestUser, group.getGroupId());

		_assertSearch(
			assetTag, Collections.emptyList(), UserTestUtil.addUser(),
			group.getGroupId());
		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			UserTestUtil.addUser(group.getGroupId()), group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				guestUser)) {

			_assertTagNames(
				Collections.emptyList(),
				AssetTagServiceUtil.search(
					group.getGroupId(), assetTag.getName(), QueryUtil.ALL_POS,
					QueryUtil.ALL_POS));
		}

		LayoutTestUtil.addTypeContentLayout(group);

		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()), guestUser,
			group.getGroupId());
	}

	private void _testSearchWithRestrictedSite() throws Exception {
		Group group = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_RESTRICTED);

		AssetTag assetTag = _addTag(group);
		User guestUser = UserLocalServiceUtil.getGuestUser(
			group.getCompanyId());

		_assertSearch(
			assetTag, Collections.emptyList(), guestUser, group.getGroupId());

		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()),
			UserTestUtil.addUser(group.getGroupId()), group.getGroupId());

		LayoutTestUtil.addTypeContentLayout(group);

		_assertSearch(
			assetTag, Collections.singletonList(assetTag.getName()), guestUser,
			group.getGroupId());
	}

	@DeleteAfterTestRun
	private Company _company;

	@DeleteAfterTestRun
	private Group _group;

}