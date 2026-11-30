/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.internal.resource.v1_0;

import com.liferay.headless.delivery.dto.v1_0.ContentSetProvider;
import com.liferay.headless.delivery.internal.resource.v1_0.util.ContentSetProviderUtil;
import com.liferay.headless.delivery.resource.v1_0.ContentSetProviderResource;
import com.liferay.info.collection.provider.InfoCollectionProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Thiago Buarque
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/content-set-provider.properties",
	scope = ServiceScope.PROTOTYPE, service = ContentSetProviderResource.class
)
public class ContentSetProviderResourceImpl
	extends BaseContentSetProviderResourceImpl {

	@Override
	public Page<ContentSetProvider> getSiteContentSetProvidersPage(
			Long siteId, String search, Pagination pagination)
		throws Exception {

		return ContentSetProviderUtil.getContentSetProvidersPage(
			_groupLocalService.getGroup(siteId), _layoutServiceContextHelper,
			pagination, search, ContentSetProvider::getTitle,
			() -> transform(
				_infoItemServiceRegistry.getAllInfoItemServices(
					(Class<InfoCollectionProvider<?>>)
						(Class<?>)InfoCollectionProvider.class),
				infoCollectionProvider -> {
					if (!infoCollectionProvider.isAvailable()) {
						return null;
					}

					return _toContentSetProvider(infoCollectionProvider);
				}),
			contextUser);
	}

	private ContentSetProvider _toContentSetProvider(
		InfoCollectionProvider<?> infoCollectionProvider) {

		return new ContentSetProvider() {
			{
				setItemSubtype(
					() -> ContentSetProviderUtil.getItemSubtype(
						infoCollectionProvider));
				setItemType(infoCollectionProvider::getCollectionItemClassName);
				setKey(infoCollectionProvider::getKey);
				setTitle(
					() -> infoCollectionProvider.getLabel(
						contextAcceptLanguage.getPreferredLocale()));
			}
		};
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private LayoutServiceContextHelper _layoutServiceContextHelper;

}