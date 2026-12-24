/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.content.web.internal.exportimport.portlet.preferences.processor;

import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataException;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.lar.StagedModelDataHandlerUtil;
import com.liferay.exportimport.kernel.staging.MergeLayoutPrototypesThreadLocal;
import com.liferay.exportimport.portlet.preferences.processor.Capability;
import com.liferay.exportimport.portlet.preferences.processor.ExportImportPortletPreferencesProcessor;
import com.liferay.exportimport.portlet.preferences.processor.ExportImportPortletPreferencesProcessorHelper;
import com.liferay.exportimport.portlet.preferences.processor.base.BaseExportImportPortletPreferencesProcessor;
import com.liferay.journal.constants.JournalConstants;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.xml.Element;

import jakarta.portlet.PortletPreferences;
import jakarta.portlet.ReadOnlyException;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Petteri Karttunen
 */
@Component(
	property = "jakarta.portlet.name=" + JournalContentPortletKeys.JOURNAL_CONTENT,
	service = ExportImportPortletPreferencesProcessor.class
)
public class JournalContentExportImportPortletPreferencesProcessor
	extends BaseExportImportPortletPreferencesProcessor {

	@Override
	public List<Capability> getExportCapabilities() {
		return ListUtil.fromArray(
			_journalContentMetadataExporterImporterCapability);
	}

	@Override
	public List<Capability> getImportCapabilities() {
		return ListUtil.fromArray(
			_journalContentMetadataExporterImporterCapability,
			_referencedStagedModelImporterCapability);
	}

	@Override
	public boolean isPublishDisplayedContent() {
		return ExportImportThreadLocal.isPortletStagingInProcess();
	}

	@Override
	public void processExportPortletPreferences(
			long companyId, PortletPreferences portletPreferences)
		throws PortletDataException {

		_updateLegacyPortletPreferences(portletPreferences);

		_exportImportPortletPreferencesProcessorHelper.
			updateGroupExportPortletPreferencesExternalReferenceCode(
				companyId, "articleGroupExternalReferenceCode",
				portletPreferences);
	}

	@Override
	public PortletPreferences processExportPortletPreferences(
			PortletDataContext portletDataContext,
			PortletPreferences portletPreferences)
		throws PortletDataException {

		try {
			portletDataContext.addPortletPermissions(
				JournalConstants.RESOURCE_NAME);
		}
		catch (PortalException portalException) {
			throw _getPortletDataException(
				portalException, "Unable to export portlet permissions",
				PortletDataException.EXPORT_PORTLET_PERMISSIONS);
		}

		boolean exportPortletData = false;

		if (MapUtil.getBoolean(
				portletDataContext.getParameterMap(),
				PortletDataHandlerKeys.PORTLET_DATA) ||
			!MergeLayoutPrototypesThreadLocal.isInProgress()) {

			exportPortletData = true;
		}

		if (exportPortletData) {
			_updateLegacyPortletPreferences(portletPreferences);
		}

		Group articleGroup = _getArticleGroup(
			portletDataContext, portletPreferences);

		try {
			updateExportPortletPreferencesExternalReferenceCodes(
				portletDataContext,
				_portletLocalService.getPortletById(
					portletDataContext.getCompanyId(),
					portletDataContext.getPortletId()),
				portletPreferences, "articleGroupExternalReferenceCode",
				Group.class.getName());
		}
		catch (Exception exception) {
			throw _getPortletDataException(
				exception, "Unable to update portlet preferences during export",
				PortletDataException.EXPORT_PORTLET_DATA);
		}

		if (exportPortletData) {
			_exportArticle(
				portletDataContext, portletPreferences, articleGroup);
		}

		return portletPreferences;
	}

	@Override
	public void processImportPortletPreferences(
			long companyId, PortletPreferences portletPreferences)
		throws PortletDataException {

		_exportImportPortletPreferencesProcessorHelper.
			updateGroupImportPortletPreferencesExternalReferenceCode(
				companyId, "articleGroupExternalReferenceCode",
				portletPreferences);
	}

	@Override
	public void processImportPortletPreferences(
			long companyId, PortletPreferences portletPreferences,
			boolean staging)
		throws PortletDataException {

		_updateRenamedPortletPreferences(portletPreferences);

		if (staging) {
			processImportPortletPreferences(companyId, portletPreferences);
		}
	}

	@Override
	public PortletPreferences processImportPortletPreferences(
			PortletDataContext portletDataContext,
			PortletPreferences portletPreferences)
		throws PortletDataException {

		try {
			portletDataContext.importPortletPermissions(
				JournalConstants.RESOURCE_NAME);
		}
		catch (PortalException portalException) {
			throw _getPortletDataException(
				portalException, "Unable to import portlet permissions",
				PortletDataException.IMPORT_PORTLET_PERMISSIONS);
		}

		_updateRenamedPortletPreferences(portletPreferences);

		try {
			Company company = _companyLocalService.getCompanyById(
				portletDataContext.getCompanyId());

			Group companyGroup = company.getGroup();

			updateImportPortletPreferencesExternalReferenceCodes(
				portletDataContext, portletPreferences,
				"articleGroupExternalReferenceCode", Group.class,
				companyGroup.getGroupId());

			return portletPreferences;
		}
		catch (Exception exception) {
			throw _getPortletDataException(
				exception, "Unable to update portlet preferences during import",
				PortletDataException.IMPORT_PORTLET_DATA);
		}
	}

	@Override
	protected String getExportPortletPreferencesValue(
		PortletDataContext portletDataContext, Portlet portlet,
		String className, long primaryKeyLong) {

		return null;
	}

	@Override
	protected String getImportPortletPreferencesNewExternalReferenceCode(
		PortletDataContext portletDataContext, Class<?> clazz,
		long companyGroupId, Map<String, String[]> primaryKeys,
		String externalReferenceCode) {

		if (!clazz.equals(Group.class)) {
			return null;
		}

		Group group = _groupLocalService.fetchGroupByExternalReferenceCode(
			externalReferenceCode, portletDataContext.getCompanyId());

		if (group == null) {
			return null;
		}

		return externalReferenceCode;
	}

	@Override
	protected Long getImportPortletPreferencesNewValue(
		PortletDataContext portletDataContext, Class<?> clazz,
		long companyGroupId, Map<Long, Long> primaryKeys,
		String portletPreferencesOldValue) {

		return null;
	}

	private void _exportArticle(
			PortletDataContext portletDataContext,
			PortletPreferences portletPreferences, Group articleGroup)
		throws PortletDataException {

		String articleExternalReferenceCode = portletPreferences.getValue(
			"articleExternalReferenceCode", null);

		String portletId = portletDataContext.getPortletId();

		if (Validator.isNull(articleExternalReferenceCode)) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"No journal article external reference code found in " +
						"preferences of portlet " + portletId);
			}

			return;
		}

		if (articleGroup == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"No group found in preferences of portlet " + portletId);
			}

			return;
		}

		if (ExportImportThreadLocal.isStagingInProcess() &&
			!articleGroup.isStagedPortlet(JournalPortletKeys.JOURNAL)) {

			if (_log.isDebugEnabled()) {
				_log.debug(
					"Journal article is not staged in the site " +
						articleGroup.getName());
			}

			return;
		}

		JournalArticle article =
			_journalArticleLocalService.
				fetchLatestArticleByExternalReferenceCode(
					articleGroup.getGroupId(), articleExternalReferenceCode,
					new int[] {
						WorkflowConstants.STATUS_APPROVED,
						WorkflowConstants.STATUS_EXPIRED,
						WorkflowConstants.STATUS_SCHEDULED
					});

		if (article == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Portlet ", portletId,
						" refers to an invalid external reference code ",
						articleExternalReferenceCode));
			}

			return;
		}

		long scopeGroupId = portletDataContext.getScopeGroupId();

		try {
			portletDataContext.setScopeGroupId(articleGroup.getGroupId());

			Element articleElement = portletDataContext.getExportDataElement(
				article);

			if (!GetterUtil.getBoolean(
					articleElement.attributeValue("articleAdded"))) {

				articleElement.addAttribute("articleAdded", "true");

				StagedModelDataHandlerUtil.exportReferenceStagedModel(
					portletDataContext, portletId, article);
			}

			_exportDDMTemplate(portletDataContext, portletPreferences, article);
		}
		finally {
			portletDataContext.setScopeGroupId(scopeGroupId);
		}
	}

	private void _exportDDMTemplate(
			PortletDataContext portletDataContext,
			PortletPreferences portletPreferences, JournalArticle article)
		throws PortletDataException {

		String ddmTemplateExternalReferenceCode = portletPreferences.getValue(
			"ddmTemplateExternalReferenceCode", null);

		if (Validator.isNull(ddmTemplateExternalReferenceCode)) {
			return;
		}

		DDMTemplate ddmTemplate =
			_ddmTemplateLocalService.fetchDDMTemplateByExternalReferenceCode(
				ddmTemplateExternalReferenceCode, article.getGroupId(), true);

		if ((ddmTemplate == null) ||
			Objects.equals(
				article.getDDMTemplateKey(), ddmTemplate.getTemplateKey())) {

			return;
		}

		StagedModelDataHandlerUtil.exportReferenceStagedModel(
			portletDataContext, article, ddmTemplate,
			PortletDataContext.REFERENCE_TYPE_STRONG);
	}

	private Group _getArticleGroup(
		PortletDataContext portletDataContext,
		PortletPreferences portletPreferences) {

		String articleGroupExternalReferenceCode = portletPreferences.getValue(
			"articleGroupExternalReferenceCode", null);

		if (Validator.isNull(articleGroupExternalReferenceCode)) {
			return _groupLocalService.fetchGroup(
				portletDataContext.getScopeGroupId());
		}

		return _groupLocalService.fetchGroupByExternalReferenceCode(
			articleGroupExternalReferenceCode,
			portletDataContext.getCompanyId());
	}

	private PortletDataException _getPortletDataException(
		Exception exception, String message, int type) {

		PortletDataException portletDataException = new PortletDataException(
			message, exception);

		portletDataException.setPortletId(
			JournalContentPortletKeys.JOURNAL_CONTENT);
		portletDataException.setType(type);

		return portletDataException;
	}

	private void _updateLegacyPortletPreferences(
			PortletPreferences portletPreferences)
		throws PortletDataException {

		String articleId = portletPreferences.getValue("articleId", null);

		if (Validator.isNull(articleId)) {
			return;
		}

		long articleGroupId = GetterUtil.getLong(
			portletPreferences.getValue("articleGroupId", null));

		if (articleGroupId <= 0) {
			articleGroupId = GetterUtil.getLong(
				portletPreferences.getValue("groupId", null));
		}

		if (articleGroupId <= 0) {
			return;
		}

		Group group = _groupLocalService.fetchGroup(articleGroupId);

		if (group == null) {
			return;
		}

		JournalArticle article = _journalArticleLocalService.fetchArticle(
			articleGroupId, articleId);

		if (article == null) {
			return;
		}

		try {
			portletPreferences.reset("articleGroupId");
			portletPreferences.reset("articleId");
			portletPreferences.reset("groupId");
			portletPreferences.setValue(
				"articleExternalReferenceCode",
				article.getExternalReferenceCode());
			portletPreferences.setValue(
				"articleGroupExternalReferenceCode",
				group.getExternalReferenceCode());
		}
		catch (ReadOnlyException readOnlyException) {
			throw _getPortletDataException(
				readOnlyException,
				"Unable to update portlet preferences during export",
				PortletDataException.EXPORT_PORTLET_DATA);
		}
	}

	private void _updateRenamedPortletPreference(
			String newKey, String oldKey, PortletPreferences portletPreferences)
		throws ReadOnlyException {

		String value = portletPreferences.getValue(oldKey, null);

		if (value == null) {
			return;
		}

		portletPreferences.reset(oldKey);

		if (Validator.isNull(portletPreferences.getValue(newKey, null))) {
			portletPreferences.setValue(newKey, value);
		}
	}

	private void _updateRenamedPortletPreferences(
			PortletPreferences portletPreferences)
		throws PortletDataException {

		try {
			_updateRenamedPortletPreference(
				"articleGroupExternalReferenceCode",
				"groupExternalReferenceCode", portletPreferences);
			_updateRenamedPortletPreference(
				"articleGroupId", "groupId", portletPreferences);
		}
		catch (ReadOnlyException readOnlyException) {
			throw _getPortletDataException(
				readOnlyException,
				"Unable to update portlet preferences during import",
				PortletDataException.IMPORT_PORTLET_DATA);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		JournalContentExportImportPortletPreferencesProcessor.class);

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private DDMTemplateLocalService _ddmTemplateLocalService;

	@Reference
	private ExportImportPortletPreferencesProcessorHelper
		_exportImportPortletPreferencesProcessorHelper;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private JournalArticleLocalService _journalArticleLocalService;

	private final JournalContentMetadataExporterImporterCapability
		_journalContentMetadataExporterImporterCapability =
			new JournalContentMetadataExporterImporterCapability();

	@Reference
	private PortletLocalService _portletLocalService;

	@Reference(target = "(name=ReferencedStagedModelImporter)")
	private Capability _referencedStagedModelImporterCapability;

}