/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.categories.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.exception.NoSuchCategoryException;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetCategoryConstants;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetCategoryService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyService;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.OrderByComparatorFactoryUtil;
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
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class AssetCategoryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_assetVocabulary = _assetVocabularyLocalService.addVocabulary(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext());
	}

	@Test
	public void testAddCategory() throws Exception {
		AssetCategory assetCategory = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), _assetVocabulary.getVocabularyId(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_testAddCategory(
			String.valueOf(assetCategory.getPrimaryKey()), RoleConstants.GUEST);
		_testAddCategory(
			String.valueOf(assetCategory.getPrimaryKey()), RoleConstants.OWNER);
		_testAddCategory(
			String.valueOf(assetCategory.getPrimaryKey()),
			RoleConstants.SITE_MEMBER);

		_testAddCategorySystem();
	}

	@Test
	@TestInfo("LPD-121710")
	public void testGetChildCategories() throws Exception {
		AssetCategory parentAssetCategory = _addAssetCategory(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);

		AssetCategory assetCategory1 = _addAssetCategory(
			parentAssetCategory.getCategoryId());
		AssetCategory assetCategory2 = _addAssetCategory(
			parentAssetCategory.getCategoryId());

		_testWithoutParentCategoryViewPermission(
			parentAssetCategory, Arrays.asList(assetCategory2, assetCategory1),
			Collections.emptyList(),
			() -> _assetCategoryService.getChildCategories(
				parentAssetCategory.getCategoryId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, _orderByComparator));
		_testWithoutVocabularyViewPermission(
			Arrays.asList(assetCategory2, assetCategory1),
			Collections.emptyList(),
			() -> _assetCategoryService.getChildCategories(
				parentAssetCategory.getCategoryId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, _orderByComparator));
	}

	@Test
	@TestInfo("LPD-121710")
	public void testGetChildCategoriesCount() throws Exception {
		AssetCategory parentAssetCategory = _addAssetCategory(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);

		_addAssetCategory(parentAssetCategory.getCategoryId());
		_addAssetCategory(parentAssetCategory.getCategoryId());

		_testWithoutParentCategoryViewPermission(
			parentAssetCategory, 2, 0,
			() -> _assetCategoryService.getChildCategoriesCount(
				parentAssetCategory.getCategoryId()));
		_testWithoutVocabularyViewPermission(
			2, 0,
			() -> _assetCategoryService.getChildCategoriesCount(
				parentAssetCategory.getCategoryId()));
	}

	@Test
	public void testGetOrAddEmptyCategory() throws Exception {

		// Lazy referencing disabled

		try {
			_assetCategoryService.getOrAddEmptyCategory(
				RandomTestUtil.randomString(), _group.getGroupId());

			Assert.fail();
		}
		catch (NoSuchCategoryException noSuchCategoryException) {
			Assert.assertNotNull(noSuchCategoryException);
		}

		// Lazy referencing enabled

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			// With permissions

			AssetCategory assetCategory =
				_assetCategoryService.getOrAddEmptyCategory(
					RandomTestUtil.randomString(), _group.getGroupId());

			Assert.assertNotNull(assetCategory);

			// Without permissions

			User user = UserTestUtil.addGroupUser(
				_group, RoleConstants.SITE_MEMBER);

			PermissionChecker permissionChecker =
				PermissionCheckerFactoryUtil.create(user);

			try (ContextUserReplace contextUserReplace = new ContextUserReplace(
					user, permissionChecker)) {

				_assetCategoryService.getOrAddEmptyCategory(
					RandomTestUtil.randomString(), user.getGroupId());

				Assert.fail();
			}
			catch (PrincipalException.MustHavePermission principalException) {
				Assert.assertNotNull(principalException);
			}

			// Without permissions, existing category

			String externalReferenceCode = RandomTestUtil.randomString();

			_assetCategoryLocalService.addCategory(
				externalReferenceCode, TestPropsValues.getUserId(),
				_group.getGroupId(),
				AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				_assetVocabulary.getVocabularyId(), false, null,
				new ServiceContext());

			assetCategory = _assetCategoryService.getOrAddEmptyCategory(
				externalReferenceCode, _group.getGroupId());

			Assert.assertNotNull(assetCategory);
		}
	}

	@Test
	@TestInfo("LPD-79415")
	public void testGetOrAddEmptyCategoryWithAncestors() throws Exception {
		Assert.assertThrows(
			NoSuchCategoryException.class,
			() -> _assetCategoryService.getOrAddEmptyCategoryWithAncestors(
				RandomTestUtil.randomString(), _group.getGroupId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user));
			SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> _assetCategoryService.getOrAddEmptyCategoryWithAncestors(
					RandomTestUtil.randomString(), _group.getGroupId(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString()));

			RoleTestUtil.addResourcePermission(
				role, "com.liferay.asset.categories",
				ResourceConstants.SCOPE_GROUP,
				String.valueOf(_group.getGroupId()), ActionKeys.ADD_CATEGORY);

			Assert.assertThrows(
				PrincipalException.class,
				() -> _assetCategoryService.getOrAddEmptyCategoryWithAncestors(
					RandomTestUtil.randomString(), _group.getGroupId(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString()));

			AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
				_group.getGroupId());

			String parentCategoryExternalReferenceCode =
				RandomTestUtil.randomString();

			AssetCategory assetCategory =
				_assetCategoryService.getOrAddEmptyCategoryWithAncestors(
					RandomTestUtil.randomString(), _group.getGroupId(),
					parentCategoryExternalReferenceCode,
					assetVocabulary.getExternalReferenceCode());

			Assert.assertNotNull(
				_assetCategoryLocalService.
					fetchAssetCategoryByExternalReferenceCode(
						parentCategoryExternalReferenceCode,
						_group.getGroupId()));

			Assert.assertEquals(
				assetVocabulary.getVocabularyId(),
				assetCategory.getVocabularyId());

			RoleTestUtil.addResourcePermission(
				role, "com.liferay.asset.categories",
				ResourceConstants.SCOPE_GROUP,
				String.valueOf(_group.getGroupId()), ActionKeys.ADD_VOCABULARY);

			parentCategoryExternalReferenceCode = RandomTestUtil.randomString();
			String vocabularyExternalReferenceCode =
				RandomTestUtil.randomString();

			_assetCategoryService.getOrAddEmptyCategoryWithAncestors(
				RandomTestUtil.randomString(), _group.getGroupId(),
				parentCategoryExternalReferenceCode,
				vocabularyExternalReferenceCode);

			Assert.assertNotNull(
				_assetCategoryLocalService.
					fetchAssetCategoryByExternalReferenceCode(
						parentCategoryExternalReferenceCode,
						_group.getGroupId()));
			Assert.assertNotNull(
				_assetVocabularyLocalService.
					fetchAssetVocabularyByExternalReferenceCode(
						vocabularyExternalReferenceCode, _group.getGroupId()));
		}
		finally {
			_roleLocalService.deleteRole(role);
			_userLocalService.deleteUser(user);
		}
	}

	@Test
	@TestInfo("LPD-121710")
	public void testGetVocabularyCategories() throws Exception {
		AssetCategory parentAssetCategory = _addAssetCategory(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);

		AssetCategory assetCategory1 = _addAssetCategory(
			parentAssetCategory.getCategoryId());
		AssetCategory assetCategory2 = _addAssetCategory(
			parentAssetCategory.getCategoryId());

		_testWithoutParentCategoryViewPermission(
			parentAssetCategory, Arrays.asList(assetCategory2, assetCategory1),
			Collections.emptyList(),
			() -> _assetCategoryService.getVocabularyCategories(
				_group.getGroupId(), parentAssetCategory.getCategoryId(),
				_assetVocabulary.getVocabularyId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, _orderByComparator));
		_testWithoutVocabularyViewPermission(
			Arrays.asList(assetCategory2, assetCategory1),
			Collections.emptyList(),
			() -> _assetCategoryService.getVocabularyCategories(
				_group.getGroupId(), parentAssetCategory.getCategoryId(),
				_assetVocabulary.getVocabularyId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, _orderByComparator));

		_testWithoutVocabularyViewPermission(
			Collections.singletonList(assetCategory1), Collections.emptyList(),
			() -> _assetCategoryService.getVocabularyCategories(
				_group.getGroupId(), assetCategory1.getName(),
				_assetVocabulary.getVocabularyId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, _orderByComparator));
	}

	@Test
	@TestInfo("LPD-121710")
	public void testGetVocabularyCategoriesCount() throws Exception {
		AssetCategory parentAssetCategory = _addAssetCategory(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);

		AssetCategory assetCategory = _addAssetCategory(
			parentAssetCategory.getCategoryId());

		_addAssetCategory(parentAssetCategory.getCategoryId());

		_testWithoutParentCategoryViewPermission(
			parentAssetCategory, 2, 0,
			() -> _assetCategoryService.getVocabularyCategoriesCount(
				_group.getGroupId(), parentAssetCategory.getCategoryId(),
				_assetVocabulary.getVocabularyId()));

		_testWithoutVocabularyViewPermission(
			1, 0,
			() -> _assetCategoryService.getVocabularyCategoriesCount(
				_group.getGroupId(), assetCategory.getName(),
				_assetVocabulary.getVocabularyId()));

		_testWithoutVocabularyViewPermission(
			2, 0,
			() -> _assetCategoryService.getVocabularyCategoriesCount(
				_group.getGroupId(), parentAssetCategory.getCategoryId(),
				_assetVocabulary.getVocabularyId()));

		_testWithoutVocabularyViewPermission(
			3, 0,
			() -> _assetCategoryService.getVocabularyCategoriesCount(
				_group.getGroupId(), _assetVocabulary.getVocabularyId()));
	}

	@Test
	@TestInfo("LPD-121710")
	public void testGetVocabularyRootCategories() throws Exception {
		AssetCategory assetCategory1 = _addAssetCategory(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);
		AssetCategory assetCategory2 = _addAssetCategory(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);

		_testWithoutVocabularyViewPermission(
			Arrays.asList(assetCategory2, assetCategory1),
			Collections.emptyList(),
			() -> _assetCategoryService.getVocabularyRootCategories(
				_group.getGroupId(), _assetVocabulary.getVocabularyId(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, _orderByComparator));
	}

	@Test
	@TestInfo("LPD-121710")
	public void testGetVocabularyRootCategoriesCount() throws Exception {
		_addAssetCategory(AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);
		_addAssetCategory(AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);

		_testWithoutVocabularyViewPermission(
			2, 0,
			() -> _assetCategoryService.getVocabularyRootCategoriesCount(
				_group.getGroupId(), _assetVocabulary.getVocabularyId()));
	}

	@Test
	@TestInfo("LPD-121710")
	public void testSearch() throws Exception {
		_testSearchWithoutParentGroupPermission();
		_testSearchWithoutVocabularyViewPermission();
	}

	private AssetCategory _addAssetCategory(long parentCategoryId)
		throws Exception {

		return AssetTestUtil.addCategory(
			_group.getGroupId(), _assetVocabulary.getVocabularyId(),
			parentCategoryId);
	}

	private void _addViewPermission(String className, long classPK)
		throws Exception {

		_setViewPermission(className, classPK, RoleConstants.GUEST);
		_setViewPermission(className, classPK, RoleConstants.SITE_MEMBER);
	}

	private void _assertResult(
			Object expectedResult,
			UnsafeSupplier<Object, Exception> unsafeSupplier, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			Assert.assertEquals(expectedResult, unsafeSupplier.get());
		}
	}

	private void _removeViewPermission(String className, long classPK)
		throws Exception {

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, className, ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(classPK), ActionKeys.VIEW);
		RoleTestUtil.removeResourcePermission(
			RoleConstants.SITE_MEMBER, className,
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(classPK),
			ActionKeys.VIEW);
	}

	private void _setViewPermission(
			String className, long classPK, String roleName)
		throws Exception {

		Role role = _roleLocalService.getRole(_group.getCompanyId(), roleName);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), className,
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(classPK),
			role.getRoleId(), new String[] {ActionKeys.VIEW});
	}

	private void _testAddCategory(String primKey, String roleName)
		throws Exception {

		Role role = _roleLocalService.getRole(_group.getCompanyId(), roleName);

		ResourcePermission resourcePermission =
			_resourcePermissionLocalService.getResourcePermission(
				_group.getCompanyId(), AssetCategory.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL, primKey, role.getRoleId());

		Assert.assertTrue(resourcePermission.hasActionId(ActionKeys.VIEW));
	}

	private void _testAddCategorySystem() throws Exception {
		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		User user = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_ADMINISTRATOR);

		PermissionThreadLocal.setPermissionChecker(
			_permissionCheckerFactory.create(user));

		Assert.assertNotNull(
			_assetCategoryService.addCategory(
				RandomTestUtil.randomString(), _group.getGroupId(),
				AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				_assetVocabulary.getVocabularyId(), false, null,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId())));

		try {
			_assetCategoryService.addCategory(
				RandomTestUtil.randomString(), _group.getGroupId(),
				AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				_assetVocabulary.getVocabularyId(), true, null,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

			Assert.fail();
		}
		catch (PrincipalException.MustBeCompanyAdmin principalException) {
			Assert.assertNotNull(principalException);
		}

		PermissionThreadLocal.setPermissionChecker(originalPermissionChecker);

		_userLocalService.deleteUser(user);
	}

	private void _testSearchWithoutParentGroupPermission() throws Exception {
		AssetCategory assetCategory1 = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), _assetVocabulary.getVocabularyId(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
		AssetCategory assetCategory2 = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), _assetVocabulary.getVocabularyId(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, AssetCategory.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(assetCategory1.getCategoryId()), ActionKeys.VIEW);

		Group childGroup = GroupTestUtil.addGroup(_group.getGroupId());

		User siteAdministratorUser = UserTestUtil.addUser(
			childGroup.getGroupId());

		Role siteAdministratorRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.SITE_ADMINISTRATOR);

		_userGroupRoleLocalService.addUserGroupRole(
			siteAdministratorUser.getUserId(), childGroup.getGroupId(),
			siteAdministratorRole.getRoleId());

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				_permissionCheckerFactory.create(siteAdministratorUser));

			JSONArray jsonArray = _assetCategoryService.search(
				new long[] {_group.getGroupId(), childGroup.getGroupId()},
				StringPool.BLANK,
				new long[] {_assetVocabulary.getVocabularyId()},
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
				String.valueOf(jsonArray.get(0)));

			Assert.assertEquals(
				assetCategory2.getCategoryId(),
				jsonObject.getLong("categoryId"));

			Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());
		}
		finally {
			_userLocalService.deleteUser(siteAdministratorUser.getUserId());

			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	private void _testSearchWithoutVocabularyViewPermission() throws Exception {
		AssetCategory assetCategory = _addAssetCategory(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID);

		_testWithoutVocabularyViewPermission(
			Collections.singletonList(assetCategory), Collections.emptyList(),
			() -> _assetCategoryService.search(
				_group.getGroupId(), assetCategory.getName(),
				_assetVocabulary.getVocabularyId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, _orderByComparator));
	}

	private void _testWithoutParentCategoryViewPermission(
			AssetCategory parentAssetCategory, Object expectedResult,
			Object expectedResultWithoutPermission,
			UnsafeSupplier<Object, Exception> unsafeSupplier)
		throws Exception {

		User user = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_MEMBER);

		_assertResult(expectedResult, unsafeSupplier, user);

		_removeViewPermission(
			AssetCategory.class.getName(), parentAssetCategory.getCategoryId());

		_assertResult(
			expectedResult, unsafeSupplier, TestPropsValues.getUser());
		_assertResult(expectedResultWithoutPermission, unsafeSupplier, user);

		_addViewPermission(
			AssetCategory.class.getName(), parentAssetCategory.getCategoryId());
	}

	private void _testWithoutVocabularyViewPermission(
			Object expectedResult, Object expectedResultWithoutPermission,
			UnsafeSupplier<Object, Exception> unsafeSupplier)
		throws Exception {

		User ownerUser = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_MEMBER);

		_assetVocabulary.setUserId(ownerUser.getUserId());

		_assetVocabulary = _assetVocabularyLocalService.updateAssetVocabulary(
			_assetVocabulary);

		User user = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_MEMBER);

		_assertResult(expectedResult, unsafeSupplier, user);

		_removeViewPermission(
			AssetVocabulary.class.getName(),
			_assetVocabulary.getVocabularyId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _assetVocabularyService.getVocabulary(
					_assetVocabulary.getVocabularyId()));
		}

		_assertResult(
			expectedResult, unsafeSupplier, TestPropsValues.getUser());
		_assertResult(expectedResult, unsafeSupplier, ownerUser);
		_assertResult(expectedResultWithoutPermission, unsafeSupplier, user);

		_addViewPermission(
			AssetVocabulary.class.getName(),
			_assetVocabulary.getVocabularyId());
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetCategoryService _assetCategoryService;

	private AssetVocabulary _assetVocabulary;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private AssetVocabularyService _assetVocabularyService;

	@DeleteAfterTestRun
	private Group _group;

	private final OrderByComparator<AssetCategory> _orderByComparator =
		OrderByComparatorFactoryUtil.create(
			"AssetCategory", "categoryId", false);

	@Inject
	private PermissionCheckerFactory _permissionCheckerFactory;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}