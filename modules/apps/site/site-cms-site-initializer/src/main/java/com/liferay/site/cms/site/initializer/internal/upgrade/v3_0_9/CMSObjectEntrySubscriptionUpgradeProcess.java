/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_9;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;

/**
 * @author Jan Brychta
 */
public class CMSObjectEntrySubscriptionUpgradeProcess extends UpgradeProcess {

	public CMSObjectEntrySubscriptionUpgradeProcess(
		CompanyLocalService companyLocalService,
		ObjectActionLocalService objectActionLocalService,
		ObjectDefinitionLocalService objectDefinitionLocalService) {

		_companyLocalService = companyLocalService;
		_objectActionLocalService = objectActionLocalService;
		_objectDefinitionLocalService = objectDefinitionLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		_companyLocalService.forEachCompanyId(this::_upgradeCompany);
	}

	private void _upgradeCompany(long companyId) throws PortalException {
		for (String externalReferenceCode : _EXTERNAL_REFERENCE_CODES) {
			ObjectDefinition objectDefinition =
				_objectDefinitionLocalService.
					fetchObjectDefinitionByExternalReferenceCode(
						externalReferenceCode, companyId);

			if ((objectDefinition == null) ||
				objectDefinition.isEnableObjectEntrySubscription()) {

				continue;
			}

			objectDefinition.setEnableObjectEntrySubscription(true);

			objectDefinition =
				_objectDefinitionLocalService.updateObjectDefinition(
					objectDefinition);

			_objectActionLocalService.addOrUpdateSubscriptionObjectActions(
				objectDefinition);
		}
	}

	private static final String[] _EXTERNAL_REFERENCE_CODES = {
		"L_CMS_BASIC_DOCUMENT", "L_CMS_BASIC_WEB_CONTENT", "L_CMS_BLOG",
		"L_CMS_EXTERNAL_VIDEO"
	};

	private final CompanyLocalService _companyLocalService;
	private final ObjectActionLocalService _objectActionLocalService;
	private final ObjectDefinitionLocalService _objectDefinitionLocalService;

}