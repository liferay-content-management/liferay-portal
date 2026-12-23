/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.provider;

import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.portal.kernel.model.User;

/**
 * @author Mikel Lorza
 */
public interface LayoutSEOStructuredDataProvider {

	public LayoutSEOStructuredData getLayoutSEOStructuredData(long classPK);

	public String getTimeZoneId(long classPK, String infoFieldName, User user);

	public boolean isSupported(long classPK);

}