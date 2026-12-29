/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.content.web.internal.upgrade.v2_0_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.version.Version;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import jakarta.portlet.PortletPreferences;

import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Thiago Buarque
 */
@RunWith(Arquillian.class)
public class UpgradePortletPreferencesTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testUpgradePortletPreferences() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		String groupExternalReferenceCode = RandomTestUtil.randomString();
		String groupId = String.valueOf(RandomTestUtil.randomLong());

		Map<String, String[]> preferenceMap = HashMapBuilder.put(
			"groupExternalReferenceCode",
			new String[] {groupExternalReferenceCode}
		).put(
			"groupId", new String[] {groupId}
		).build();

		String journalContentPortletId = LayoutTestUtil.addPortletToLayout(
			layout, JournalContentPortletKeys.JOURNAL_CONTENT, preferenceMap);
		String journalPortletId = LayoutTestUtil.addPortletToLayout(
			layout, JournalPortletKeys.JOURNAL, preferenceMap);

		UpgradeProcess[] upgradeProcesses = UpgradeTestUtil.getUpgradeSteps(
			_upgradeStepRegistrator, new Version(2, 0, 0));

		UpgradeProcess upgradeProcess = upgradeProcesses[0];

		upgradeProcess.upgrade();

		upgradeProcess = upgradeProcesses[1];

		upgradeProcess.upgrade();

		_multiVMPool.clear();

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(
				layout, journalContentPortletId);

		Assert.assertEquals(
			groupExternalReferenceCode,
			portletPreferences.getValue(
				"articleGroupExternalReferenceCode", null));
		Assert.assertEquals(
			groupId, portletPreferences.getValue("articleGroupId", null));
		Assert.assertNull(
			portletPreferences.getValue("groupExternalReferenceCode", null));
		Assert.assertNull(portletPreferences.getValue("groupId", null));

		portletPreferences = LayoutTestUtil.getPortletPreferences(
			layout, journalPortletId);

		Assert.assertNull(
			portletPreferences.getValue(
				"articleGroupExternalReferenceCode", null));
		Assert.assertNull(portletPreferences.getValue("articleGroupId", null));
		Assert.assertEquals(
			groupExternalReferenceCode,
			portletPreferences.getValue("groupExternalReferenceCode", null));
		Assert.assertEquals(
			groupId, portletPreferences.getValue("groupId", null));
	}

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject(
		filter = "(&(component.name=com.liferay.journal.content.web.internal.upgrade.registry.JournalContentWebUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}