/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.content.web.internal.upgrade.v2_0_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.version.Version;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.util.Dictionary;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Thiago Buarque
 */
@RunWith(Arquillian.class)
public class JournalContentPortletInstanceConfigurationUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testUpgrade() throws Exception {
		String groupExternalReferenceCode = RandomTestUtil.randomString();

		ConfigurationTestUtil.saveConfiguration(
			_PID,
			HashMapDictionaryBuilder.<String, Object>put(
				"groupExternalReferenceCode", groupExternalReferenceCode
			).put(
				"groupId", TestPropsValues.getGroupId()
			).build());

		String companyScopedPid =
			ConfigurationTestUtil.createFactoryConfiguration(
				_PID + ".scoped",
				HashMapDictionaryBuilder.<String, Object>put(
					"companyId", TestPropsValues.getCompanyId()
				).put(
					"groupExternalReferenceCode", groupExternalReferenceCode
				).put(
					"groupId", 0L
				).build());
		String groupScopedPid =
			ConfigurationTestUtil.createFactoryConfiguration(
				_PID + ".scoped",
				HashMapDictionaryBuilder.<String, Object>put(
					"companyId", TestPropsValues.getCompanyId()
				).put(
					"groupExternalReferenceCode", groupExternalReferenceCode
				).put(
					"groupId", TestPropsValues.getGroupId()
				).build());

		try {
			UpgradeProcess[] upgradeProcesses = UpgradeTestUtil.getUpgradeSteps(
				_upgradeStepRegistrator, new Version(2, 0, 0));

			UpgradeProcess upgradeProcess = upgradeProcesses[2];

			upgradeProcess.upgrade();

			Dictionary<String, Object> properties = _getProperties(_PID);

			Assert.assertEquals(
				groupExternalReferenceCode,
				properties.get("articleGroupExternalReferenceCode"));
			Assert.assertEquals(
				TestPropsValues.getGroupId(), properties.get("articleGroupId"));
			Assert.assertNull(properties.get("groupExternalReferenceCode"));
			Assert.assertNull(properties.get("groupId"));

			properties = _getProperties(companyScopedPid);

			Assert.assertEquals(
				groupExternalReferenceCode,
				properties.get("articleGroupExternalReferenceCode"));
			Assert.assertEquals(0L, properties.get("articleGroupId"));
			Assert.assertEquals(
				TestPropsValues.getCompanyId(), properties.get("companyId"));
			Assert.assertNull(properties.get("groupExternalReferenceCode"));
			Assert.assertNull(properties.get("groupId"));

			properties = _getProperties(groupScopedPid);

			Assert.assertEquals(
				groupExternalReferenceCode,
				properties.get("articleGroupExternalReferenceCode"));
			Assert.assertNull(properties.get("articleGroupId"));
			Assert.assertEquals(
				TestPropsValues.getCompanyId(), properties.get("companyId"));
			Assert.assertNull(properties.get("groupExternalReferenceCode"));
			Assert.assertEquals(
				TestPropsValues.getGroupId(), properties.get("groupId"));
		}
		finally {
			ConfigurationTestUtil.deleteConfiguration(_PID);
			ConfigurationTestUtil.deleteFactoryConfiguration(
				companyScopedPid, _PID + ".scoped");
			ConfigurationTestUtil.deleteFactoryConfiguration(
				groupScopedPid, _PID + ".scoped");
		}
	}

	private Dictionary<String, Object> _getProperties(String pid)
		throws Exception {

		Configuration configuration = _configurationAdmin.getConfiguration(
			pid, StringPool.QUESTION);

		return configuration.getProperties();
	}

	private static final String _PID =
		"com.liferay.journal.content.web.internal.configuration." +
			"JournalContentPortletInstanceConfiguration";

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject(
		filter = "(&(component.name=com.liferay.journal.content.web.internal.upgrade.registry.JournalContentWebUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}