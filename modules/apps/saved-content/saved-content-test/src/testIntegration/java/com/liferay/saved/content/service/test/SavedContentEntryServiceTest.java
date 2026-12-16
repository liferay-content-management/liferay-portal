/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saved.content.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.info.item.provider.InfoItemPermissionProvider;
import com.liferay.info.test.util.info.item.provider.MockInfoItemPermissionProvider;
import com.liferay.info.test.util.model.MockObject;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.saved.content.model.SavedContentEntry;
import com.liferay.saved.content.service.SavedContentEntryService;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class SavedContentEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testAddSavedContentEntry() throws Exception {
		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			group.getGroupId(), 0,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), LocaleUtil.getSiteDefault(), false,
			true, serviceContext);

		User user = UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER);

		UserTestUtil.setUser(user);

		_assertMustHavePermission(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			serviceContext);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			journalArticle.getCompanyId(), JournalArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(journalArticle.getResourcePrimKey()),
			role.getRoleId(), new String[] {ActionKeys.VIEW});

		_userLocalService.addRoleUser(role.getRoleId(), user);

		_assertAddSavedContentEntry(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			serviceContext);

		MockObject mockObject = new MockObject(RandomTestUtil.randomLong());

		_assertMustHavePermission(
			MockObject.class.getName(), mockObject.getClassPK(),
			serviceContext);

		Bundle bundle = FrameworkUtil.getBundle(
			SavedContentEntryServiceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<?> serviceRegistration =
			bundleContext.registerService(
				InfoItemPermissionProvider.class,
				new MockInfoItemPermissionProvider(mockObject),
				HashMapDictionaryBuilder.<String, Object>put(
					"item.class.name", MockObject.class.getName()
				).build());

		_assertAddSavedContentEntry(
			MockObject.class.getName(), mockObject.getClassPK(),
			serviceContext);

		serviceRegistration.unregister();

		_groupLocalService.deleteGroup(group);

		_userLocalService.deleteUser(user);

		_roleLocalService.deleteRole(role);
	}

	private void _assertAddSavedContentEntry(
			String className, long classPK, ServiceContext serviceContext)
		throws Exception {

		SavedContentEntry savedContentEntry =
			_savedContentEntryService.addSavedContentEntry(
				serviceContext.getScopeGroupId(), className, classPK,
				serviceContext);

		Assert.assertEquals(className, savedContentEntry.getClassName());
		Assert.assertEquals(classPK, savedContentEntry.getClassPK());

		_resourceLocalService.deleteResource(
			savedContentEntry.getCompanyId(), SavedContentEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			savedContentEntry.getSavedContentEntryId());
	}

	private void _assertMustHavePermission(
		String className, long classPK, ServiceContext serviceContext) {

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _savedContentEntryService.addSavedContentEntry(
					serviceContext.getScopeGroupId(), className, classPK,
					serviceContext));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
		Assert.assertEquals(classPK, mustHavePermission.resourceId);
		Assert.assertEquals(className, mustHavePermission.resourceName);
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ResourceLocalService _resourceLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SavedContentEntryService _savedContentEntryService;

	@Inject
	private UserLocalService _userLocalService;

}