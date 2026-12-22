/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.layout.seo.provider;

import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.portal.kernel.model.User;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mikel Lorza
 */
@Component(
	property = "model.class.name=com.liferay.portal.kernel.model.Layout",
	service = LayoutSEOStructuredDataProvider.class
)
public class CMSLayoutLayoutSEOStructuredDataProvider
	implements LayoutSEOStructuredDataProvider {

	@Override
	public LayoutSEOStructuredData getLayoutSEOStructuredData(long classPK) {
		ObjectDefinition objectDefinition = _getObjectDefinition(classPK);

		if (objectDefinition == null) {
			return null;
		}

		return _layoutSEOStructuredDataProvider.getLayoutSEOStructuredData(
			objectDefinition.getObjectDefinitionId());
	}

	@Override
	public String getTimeZoneId(long classPK, String infoFieldName, User user) {
		ObjectDefinition objectDefinition = _getObjectDefinition(classPK);

		if (objectDefinition == null) {
			return null;
		}

		return _layoutSEOStructuredDataProvider.getTimeZoneId(
			objectDefinition.getObjectDefinitionId(), infoFieldName, user);
	}

	private ObjectDefinition _getObjectDefinition(long plid) {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(plid);

		if (layoutPageTemplateEntry == null) {
			return null;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinitionByClassName(
				layoutPageTemplateEntry.getCompanyId(),
				layoutPageTemplateEntry.getClassName());

		if ((objectDefinition == null) || !objectDefinition.isCMS()) {
			return null;
		}

		return objectDefinition;
	}

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.object.model.ObjectDefinition)"
	)
	private LayoutSEOStructuredDataProvider _layoutSEOStructuredDataProvider;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

}