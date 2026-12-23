/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.layout.seo.provider;

import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.field.setting.util.ObjectFieldSettingUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.TimeZoneUtil;

import java.util.TimeZone;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mikel Lorza
 */
@Component(
	property = "model.class.name=com.liferay.object.model.ObjectDefinition",
	service = LayoutSEOStructuredDataProvider.class
)
public class CMSObjectDefinitionLayoutSEOStructuredDataProvider
	implements LayoutSEOStructuredDataProvider {

	@Override
	public LayoutSEOStructuredData getLayoutSEOStructuredData(long classPK) {
		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(classPK);

		if ((objectDefinition == null) || !objectDefinition.isCMS()) {
			return null;
		}

		return _layoutSEOStructuredDataLocalService.
			fetchLayoutSEOStructuredData(
				objectDefinition.getCompanyId(),
				_portal.getClassNameId(ObjectDefinition.class),
				objectDefinition.getObjectDefinitionId());
	}

	@Override
	public String getTimeZoneId(long classPK, String infoFieldName, User user) {
		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			classPK, infoFieldName);

		if ((objectField == null) ||
			!objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME)) {

			return null;
		}

		if (objectField.isMetadata()) {
			TimeZone timeZone = TimeZoneUtil.getDefault();

			return timeZone.getID();
		}

		return ObjectFieldSettingUtil.getTimeZoneId(
			objectField.getObjectFieldSettings(), user);
	}

	@Override
	public boolean isSupported(long classPK) {
		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(classPK);

		if ((objectDefinition == null) || !objectDefinition.isCMS()) {
			return false;
		}

		return true;
	}

	@Reference
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private Portal _portal;

}