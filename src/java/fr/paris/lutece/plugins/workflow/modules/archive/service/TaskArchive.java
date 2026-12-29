/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.workflow.modules.archive.service;

import java.util.Locale;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import fr.paris.lutece.plugins.workflow.modules.archive.ArchivalType;
import fr.paris.lutece.plugins.workflow.modules.archive.business.ArchiveConfig;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceHistory;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;
import fr.paris.lutece.plugins.workflowcore.service.event.ResourceDeletionStartedEvent;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceHistoryService;
import fr.paris.lutece.plugins.workflowcore.service.task.SimpleTask;
import fr.paris.lutece.portal.service.daemon.AppDaemonService;
import fr.paris.lutece.portal.service.i18n.I18nService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Dependent
@Named( "workflow.taskArchive" )
public class TaskArchive extends SimpleTask
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private static final String MESSAGE_TASK_TITLE = "module.workflow.archive.task_title";

    @Inject
    private IArchiveService _archiveService;

    @Inject
    private IResourceHistoryService _resourceHistoryService;

    @Inject
    private Event<ResourceDeletionStartedEvent> deletingEvent;

    @Override
    public void processTask( int nIdResourceHistory, HttpServletRequest request, Locale locale )
    {
        ResourceWorkflow resourceWorkflow = _archiveService.getResourceWorkflowByHistory( nIdResourceHistory );
        ArchiveConfig config = _archiveService.loadConfig( this );
        if ( config == null )
        {
            LOGGER.error( "The archive task {} has no configuration: nothing is archived", getId( ) );
            return;
        }

        _archiveService.createArchiveResource( resourceWorkflow, config );

        if ( _archiveService.isResourceUpForArchival( resourceWorkflow, config ) )
        {
            if ( ArchivalType.DELETE.equals( config.getTypeArchival( ) ) )
            {
            	deletingEvent.fire( 
            			new ResourceDeletionStartedEvent( resourceWorkflow.getIdResource( ), resourceWorkflow.getResourceType( ) ) );	
            }
            AppDaemonService.signalDaemon( "archiveDaemon" );
        }
    }

    /**
     * Archives the resource if its delay is over and if every archiver is able to do it
     *
     * @param resourceWorkflow
     *            the resource
     * @param config
     *            the configuration of the task
     */
    public void doArchiveResource( ResourceWorkflow resourceWorkflow, ArchiveConfig config )
    {
        if ( _archiveService.isResourceUpForArchival( resourceWorkflow, config ) && _archiveService.canArchive( resourceWorkflow, config ) )
        {
            _archiveService.archiveResource( resourceWorkflow, this, config );
        }
    }

    @Override
    public String getTitle( Locale locale )
    {
        return I18nService.getLocalizedString( MESSAGE_TASK_TITLE, locale );
    }

    @Override
    public void doRemoveConfig( )
    {
        _archiveService.removeConfig( this );
    }

    @Override
    public void doRemoveTaskInformation( int nIdHistory )
    {
        ResourceHistory history = _resourceHistoryService.findByPrimaryKey( nIdHistory );
        _archiveService.removeArchiveResource( history.getIdResource( ), getId( ) );
    }

    /**
     * The archive trace holds no personal data: it is kept, or the daemon would archive the resource again on each run
     */
    @Override
    public void doAnonymizeTaskInformation( int nIdHistory )
    {
        // Nothing to anonymize
    }
}
