/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.struts;

import com.liferay.info.form.InfoForm;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFormProvider;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataJSONObjectMapper;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.servlet.ServletResponseUtil;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mikel Lorza
 */
@Component(
	property = "path=/cms/get-structured-data-preview",
	service = StrutsAction.class
)
public class GetStructuredDataPreviewStrutsAction implements StrutsAction {

	@Override
	public String execute(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		JSONObject jsonObject = _jsonFactory.createJSONObject();

		try {
			ThemeDisplay themeDisplay =
				(ThemeDisplay)httpServletRequest.getAttribute(
					WebKeys.THEME_DISPLAY);

			if (!themeDisplay.isSignedIn() ||
				!FeatureFlagManagerUtil.isEnabled(
					themeDisplay.getCompanyId(), "LPD-114736")) {

				throw new PrincipalException();
			}

			long objectDefinitionId = ParamUtil.getLong(
				httpServletRequest, "objectDefinitionId");

			if (objectDefinitionId != 0) {
				_objectDefinitionModelResourcePermission.check(
					themeDisplay.getPermissionChecker(), objectDefinitionId,
					ActionKeys.UPDATE);
			}

			String structuredDataJSON = _getStructuredDataJSON(
				httpServletRequest, objectDefinitionId);

			if (structuredDataJSON != null) {
				JSONObject structuredDataJSONObject =
					_layoutSEOStructuredDataJSONObjectMapper.toSampleJSONObject(
						objectDefinitionId, structuredDataJSON,
						_getInfoForm(objectDefinitionId),
						_layoutSEOStructuredDataProvider,
						LocaleUtil.fromLanguageId(
							ParamUtil.getString(
								httpServletRequest, "languageId",
								themeDisplay.getLanguageId())),
						themeDisplay);

				if (structuredDataJSONObject != null) {
					jsonObject = structuredDataJSONObject;
				}
			}
		}
		catch (Exception exception) {
			jsonObject = JSONUtil.put(
				"error",
				_language.get(
					httpServletRequest.getLocale(),
					"an-unexpected-error-occurred"));

			if (_log.isWarnEnabled()) {
				_log.warn(exception);
			}
		}

		httpServletResponse.setContentType(ContentTypes.APPLICATION_JSON);
		httpServletResponse.setStatus(HttpServletResponse.SC_OK);

		ServletResponseUtil.write(httpServletResponse, jsonObject.toString());

		return null;
	}

	private InfoForm _getInfoForm(long objectDefinitionId) throws Exception {
		if (objectDefinitionId == 0) {
			return InfoForm.builder(
			).build();
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectDefinitionId);

		InfoItemFormProvider<?> infoItemFormProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFormProvider.class, objectDefinition.getClassName());

		return infoItemFormProvider.getInfoForm();
	}

	private String _getStructuredDataJSON(
		HttpServletRequest httpServletRequest, long objectDefinitionId) {

		String structuredDataJSON = ParamUtil.getString(
			httpServletRequest, "structuredData");

		if (Validator.isNotNull(structuredDataJSON)) {
			return structuredDataJSON;
		}

		LayoutSEOStructuredData layoutSEOStructuredData =
			_layoutSEOStructuredDataProvider.getLayoutSEOStructuredData(
				objectDefinitionId);

		if (layoutSEOStructuredData == null) {
			return null;
		}

		return layoutSEOStructuredData.getData();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		GetStructuredDataPreviewStrutsAction.class);

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private LayoutSEOStructuredDataJSONObjectMapper
		_layoutSEOStructuredDataJSONObjectMapper;

	@Reference(
		target = "(model.class.name=com.liferay.object.model.ObjectDefinition)"
	)
	private LayoutSEOStructuredDataProvider _layoutSEOStructuredDataProvider;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.object.model.ObjectDefinition)"
	)
	private ModelResourcePermission<ObjectDefinition>
		_objectDefinitionModelResourcePermission;

}