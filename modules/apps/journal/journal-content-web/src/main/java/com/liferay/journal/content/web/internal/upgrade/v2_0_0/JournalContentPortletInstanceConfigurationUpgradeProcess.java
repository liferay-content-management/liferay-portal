/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.content.web.internal.upgrade.v2_0_0;

import com.liferay.journal.content.web.internal.configuration.JournalContentPortletInstanceConfiguration;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Dictionary;
import java.util.Objects;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Thiago Buarque
 */
public class JournalContentPortletInstanceConfigurationUpgradeProcess
	extends UpgradeProcess {

	public JournalContentPortletInstanceConfigurationUpgradeProcess(
		ConfigurationAdmin configurationAdmin) {

		_configurationAdmin = configurationAdmin;
	}

	@Override
	protected void doUpgrade() throws Exception {
		String pid = JournalContentPortletInstanceConfiguration.class.getName();

		Configuration[] configurations = _configurationAdmin.listConfigurations(
			StringBundler.concat(
				"(|(service.factoryPid=", pid, ".scoped)(service.pid=", pid,
				"))"));

		if (configurations == null) {
			return;
		}

		for (Configuration configuration : configurations) {
			Dictionary<String, Object> properties =
				configuration.getProperties();

			boolean modified = false;

			Object groupExternalReferenceCode = properties.remove(
				"groupExternalReferenceCode");

			if (groupExternalReferenceCode != null) {
				properties.put(
					"articleGroupExternalReferenceCode",
					groupExternalReferenceCode);

				modified = true;
			}

			Object groupId = properties.get("groupId");

			if ((groupId != null) &&
				(Objects.equals(configuration.getPid(), pid) ||
				 (GetterUtil.getLong(groupId) == 0))) {

				properties.put("articleGroupId", properties.remove("groupId"));

				modified = true;
			}

			if (!modified) {
				continue;
			}

			configuration.update(properties);
		}
	}

	private final ConfigurationAdmin _configurationAdmin;

}